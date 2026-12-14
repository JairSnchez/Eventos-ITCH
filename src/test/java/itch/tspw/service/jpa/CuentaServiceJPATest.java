package itch.tspw.service.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import itch.tspw.model.RolUsuario;

class CuentaServiceJPATest {

	@Test
	void limpiaEspaciosYPasaAMayusculas() {
		assertEquals("L2252026", CuentaServiceJPA.normalizar("  l225 2026 "));
	}

	@Test
	void estudianteYDocenteUsanNumeroDeControl() {
		assertNull(CuentaServiceJPA.errorDeFormato("22520261", RolUsuario.ESTUDIANTE));
		assertNotNull(CuentaServiceJPA.errorDeFormato("SAGJ000101AB1", RolUsuario.DOCENTE));
	}

	@Test
	void invitadoUsaRfcDeTrece() {
		assertNull(CuentaServiceJPA.errorDeFormato("SAGJ000101AB1", RolUsuario.INVITADO));
		assertNotNull(CuentaServiceJPA.errorDeFormato("SAG000101AB1", RolUsuario.INVITADO));
	}

	@Test
	void organizadorYAdministradorAceptanCualquiera() {
		assertNull(CuentaServiceJPA.errorDeFormato("ADMIN001", RolUsuario.ADMINISTRADOR));
		assertNull(CuentaServiceJPA.errorDeFormato("SAGJ000101AB1", RolUsuario.ORGANIZADOR));
		assertNotNull(CuentaServiceJPA.errorDeFormato("ABC", RolUsuario.ORGANIZADOR));
	}
}
