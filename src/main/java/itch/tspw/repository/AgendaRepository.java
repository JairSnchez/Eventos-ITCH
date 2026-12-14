package itch.tspw.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import itch.tspw.model.Agenda;

public interface AgendaRepository extends JpaRepository<Agenda, Integer> {

	List<Agenda> findByFecha(LocalDate fecha);

	List<Agenda> findByFechaBetween(LocalDate fechaInicio, LocalDate fechaFin);

	List<Agenda> findByHoraInicioBetween(LocalTime horaInicio, LocalTime horaFin);

	// Busqueda combinada: todos los criterios que vengan (no nulos) se aplican a la vez (AND).
	//  - aLas: en curso a esa hora.  horaInicio/horaFin: inicia entre esas horas.
	//  - un evento de varios dias aparece en cada dia que ocupa (fecha..fechaFin), no solo en el primero.
	@Query("SELECT a FROM Agenda a WHERE "
			+ "(:texto IS NULL OR LOWER(a.evento.titulo) LIKE LOWER(CONCAT('%', :texto, '%')) "
			+ "   OR CAST(a.id AS string) = :texto) "
			+ "AND (:lugar IS NULL OR LOWER(a.espacio.nombre) LIKE LOWER(CONCAT('%', :lugar, '%'))) "
			+ "AND (:fecha IS NULL OR (a.fecha <= :fecha AND COALESCE(a.fechaFin, a.fecha) >= :fecha)) "
			+ "AND (:fechaInicio IS NULL OR COALESCE(a.fechaFin, a.fecha) >= :fechaInicio) "
			+ "AND (:fechaFin IS NULL OR a.fecha <= :fechaFin) "
			+ "AND (:aLas IS NULL OR (a.horaInicio <= :aLas AND a.horaFin > :aLas)) "
			+ "AND (:horaInicio IS NULL OR a.horaInicio >= :horaInicio) "
			+ "AND (:horaFin IS NULL OR a.horaInicio <= :horaFin) "
			+ "ORDER BY a.fecha, a.horaInicio")
	List<Agenda> buscarFiltrado(@Param("texto") String texto, @Param("lugar") String lugar,
								 @Param("fecha") LocalDate fecha,
								 @Param("fechaInicio") LocalDate fechaInicio, @Param("fechaFin") LocalDate fechaFin,
								 @Param("horaInicio") LocalTime horaInicio, @Param("horaFin") LocalTime horaFin,
								 @Param("aLas") LocalTime aLas);

	// Agendas que todavia ocupan un espacio: OCUPADO y de hoy en adelante
	@Query("SELECT a FROM Agenda a WHERE a.espacio.id = :idEspacio AND COALESCE(a.fechaFin, a.fecha) >= :desde "
			+ "AND a.estadoDisponibilidad = itch.tspw.model.EstadoDisponibilidad.OCUPADO")
	List<Agenda> buscarVigentesPorEspacio(@Param("idEspacio") Integer idEspacio, @Param("desde") LocalDate desde);

	// Para mostrar, en el detalle de un Evento, donde y cuando se ha agendado
	List<Agenda> findByEvento_Id(Integer idEvento);

	// Busca por el nombre (titulo) del evento o el nombre del espacio, sin importar mayusculas/minusculas
	@Query("SELECT a FROM Agenda a WHERE LOWER(a.evento.titulo) LIKE LOWER(CONCAT('%', :texto, '%')) "
			+ "OR LOWER(a.espacio.nombre) LIKE LOWER(CONCAT('%', :texto, '%'))")
	List<Agenda> buscarPorNombreEventoOEspacio(@Param("texto") String texto);

	// Candidatos a traslape: registros OCUPADO del mismo espacio cuyo rango de fechas se cruza con el nuevo.
	// DISPONIBLE y CANCELADO no reservan el espacio, asi que no cuentan. Se excluye el propio id al editar.
	// El cruce exacto (fecha + hora) se revisa en el servicio, porque depende de ambas fechas y horas.
	@Query("SELECT a FROM Agenda a WHERE a.espacio.id = :idEspacio "
			+ "AND a.estadoDisponibilidad = itch.tspw.model.EstadoDisponibilidad.OCUPADO "
			+ "AND a.fecha <= :fechaFin AND COALESCE(a.fechaFin, a.fecha) >= :fechaInicio "
			+ "AND (:idExcluir IS NULL OR a.id <> :idExcluir)")
	List<Agenda> buscarCandidatosTraslape(@Param("idEspacio") Integer idEspacio,
										  @Param("fechaInicio") LocalDate fechaInicio,
										  @Param("fechaFin") LocalDate fechaFin,
										  @Param("idExcluir") Integer idExcluir);

	// El horario del evento (los registros CANCELADO son historial antiguo)
	java.util.Optional<Agenda> findFirstByEvento_IdAndEstadoDisponibilidadNotOrderByIdDesc(Integer idEvento,
			itch.tspw.model.EstadoDisponibilidad estado);
}
