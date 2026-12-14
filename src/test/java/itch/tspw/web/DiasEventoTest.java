package itch.tspw.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class DiasEventoTest {

	// Del viernes 11 al lunes 14 de diciembre de 2026
	private final LocalDate viernes = LocalDate.of(2026, 12, 11);
	private final LocalDate lunes = LocalDate.of(2026, 12, 14);

	@Test
	void sinAutorizacionNoCuentanSabadoNiDomingo() {
		assertEquals(2, DiasEvento.efectivos(viernes, lunes, false).size());
		assertEquals(4, DiasEvento.efectivos(viernes, lunes, true).size());
	}

	@Test
	void losDiasRequeridosSeRedondeanHaciaArriba() {
		assertEquals(3, DiasEvento.diasRequeridos(3, 100));
		assertEquals(3, DiasEvento.diasRequeridos(3, 80));
		assertEquals(2, DiasEvento.diasRequeridos(3, 50));
		assertEquals(1, DiasEvento.diasRequeridos(5, 1));
	}
}
