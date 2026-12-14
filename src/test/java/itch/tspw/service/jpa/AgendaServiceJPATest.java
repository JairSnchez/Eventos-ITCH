package itch.tspw.service.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import itch.tspw.model.Agenda;
import itch.tspw.repository.AgendaRepository;

class AgendaServiceJPATest {

	private AgendaServiceJPA service;
	private AgendaRepository repo;

	@BeforeEach
	void setUp() {
		repo = mock(AgendaRepository.class);
		service = new AgendaServiceJPA();
		// Inyeccion del repositorio (campo privado) sin levantar Spring
		try {
			var campo = AgendaServiceJPA.class.getDeclaredField("repoAgenda");
			campo.setAccessible(true);
			campo.set(service, repo);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private Agenda registro(LocalDate ini, LocalTime hIni, LocalDate fin, LocalTime hFin) {
		Agenda a = new Agenda();
		a.setId(1);
		a.setFecha(ini);
		a.setFechaFin(fin);
		a.setHoraInicio(hIni);
		a.setHoraFin(hFin);
		return a;
	}

	@Test
	void detectaTraslapeMismoDiaYHoras() {
		LocalDate lunes = LocalDate.of(2026, 12, 7);
		when(repo.buscarCandidatosTraslape(anyInt(), any(), any(), isNull()))
				.thenReturn(List.of(registro(lunes, LocalTime.of(9, 0), lunes, LocalTime.of(11, 0))));

		List<Agenda> r = service.buscarTraslapes(5, lunes, LocalTime.of(10, 0), lunes, LocalTime.of(12, 0), false, null);
		assertEquals(1, r.size());
	}

	@Test
	void noHayTraslapeSiLasHorasSoloSeTocan() {
		LocalDate lunes = LocalDate.of(2026, 12, 7);
		when(repo.buscarCandidatosTraslape(anyInt(), any(), any(), isNull()))
				.thenReturn(List.of(registro(lunes, LocalTime.of(9, 0), lunes, LocalTime.of(11, 0))));

		List<Agenda> r = service.buscarTraslapes(5, lunes, LocalTime.of(11, 0), lunes, LocalTime.of(12, 0), false, null);
		assertTrue(r.isEmpty());
	}

	@Test
	void enVariosDiasLasHorasSeComparanDiaPorDia() {
		// Existente: de lunes a miercoles, de 9:00 a 10:00 cada dia
		LocalDate lunes = LocalDate.of(2026, 12, 7);
		LocalDate miercoles = LocalDate.of(2026, 12, 9);
		when(repo.buscarCandidatosTraslape(anyInt(), any(), any(), isNull()))
				.thenReturn(List.of(registro(lunes, LocalTime.of(9, 0), miercoles, LocalTime.of(10, 0))));

		LocalDate martes = LocalDate.of(2026, 12, 8);
		assertTrue(service.buscarTraslapes(5, martes, LocalTime.of(8, 0), martes, LocalTime.of(9, 0), false, null).isEmpty());
		assertEquals(1, service.buscarTraslapes(5, martes, LocalTime.of(9, 30), martes, LocalTime.of(11, 0), false, null).size());
	}

	@Test
	void elFinDeSemanaNoAutorizadoNoChoca() {
		// Existente: viernes a lunes sin fin de semana; el nuevo es el sabado
		LocalDate viernes = LocalDate.of(2026, 12, 11);
		LocalDate lunes = LocalDate.of(2026, 12, 14);
		when(repo.buscarCandidatosTraslape(anyInt(), any(), any(), isNull()))
				.thenReturn(List.of(registro(viernes, LocalTime.of(9, 0), lunes, LocalTime.of(11, 0))));

		LocalDate sabado = LocalDate.of(2026, 12, 12);
		assertTrue(service.buscarTraslapes(5, sabado, LocalTime.of(9, 0), sabado, LocalTime.of(11, 0), true, null).isEmpty());
	}

	@Test
	void registroAntiguoSinFechaFinSeTomaComoUnSoloDia() {
		LocalDate lunes = LocalDate.of(2026, 12, 7);
		Agenda antiguo = registro(lunes, LocalTime.of(9, 0), null, LocalTime.of(11, 0));
		when(repo.buscarCandidatosTraslape(anyInt(), any(), any(), isNull())).thenReturn(List.of(antiguo));

		assertEquals(lunes, antiguo.getFechaFinEfectiva());
		assertTrue(service.buscarTraslapes(5, lunes, LocalTime.of(10, 0), lunes, LocalTime.of(12, 0), false, null).size() == 1);
	}
}
