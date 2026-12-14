package itch.tspw.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;

// Usuario autenticado tal como lo ve Spring Security: id, nombre, rol y si debe cambiar su contrasena.
public class UsuarioPrincipal implements UserDetails {

	private final Integer id;
	private final String username;
	private final String password;
	private final String nombreCompleto;
	private final RolUsuario rol;
	private final boolean activo;
	private final boolean debeCambiarPassword;

	public UsuarioPrincipal(Usuario u) {
		this.id = u.getId();
		this.username = u.getUsername();
		this.password = u.getPassword();
		this.nombreCompleto = u.getNombreCompleto();
		this.rol = u.getRol();
		this.activo = u.getEstatus() != null && u.getEstatus() == 1;
		this.debeCambiarPassword = u.isDebeCambiarPassword();
	}

	public Integer getIdUsuario() {
		return id;
	}

	public String getNombreCompleto() {
		return nombreCompleto;
	}

	public RolUsuario getRol() {
		return rol;
	}

	public boolean isDebeCambiarPassword() {
		return debeCambiarPassword;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
	}

	@Override
	public String getPassword() {
		return password;
	}

	@Override
	public String getUsername() {
		return username;
	}

	@Override
	public boolean isEnabled() {
		return activo;
	}
}
