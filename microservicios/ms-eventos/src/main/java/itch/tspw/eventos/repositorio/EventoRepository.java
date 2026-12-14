package itch.tspw.eventos.repositorio;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import itch.tspw.eventos.modelo.Evento;

public interface EventoRepository extends JpaRepository<Evento, Integer> {

    @Query("""
            select count(e) from Evento e
            where e.espacio.id = :espacio and e.estado = itch.tspw.eventos.modelo.EstadoEvento.PROGRAMADO
              and (:excluir is null or e.id <> :excluir)
              and e.fechaInicio <= :fin and e.fechaFin >= :inicio
              and e.horaInicio < :horaFin and e.horaFin > :horaInicio
            """)
    long traslapes(Integer espacio, LocalDate inicio, LocalDate fin, LocalTime horaInicio, LocalTime horaFin,
            Integer excluir);
}
