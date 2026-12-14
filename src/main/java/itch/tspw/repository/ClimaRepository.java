package itch.tspw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.RegistroClima;

public interface ClimaRepository extends JpaRepository<RegistroClima, Integer> {

	List<RegistroClima> findAllByOrderByFechaConsultaDesc();
}
