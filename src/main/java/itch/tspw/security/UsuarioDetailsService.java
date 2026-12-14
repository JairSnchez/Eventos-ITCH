package itch.tspw.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import itch.tspw.model.Usuario;
import itch.tspw.repository.UsuarioRepository;

// Carga la cuenta para el inicio de sesion, buscando por username en la tabla usuario.
@Service
public class UsuarioDetailsService implements UserDetailsService {

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		Usuario u = usuarioRepository.findByUsername(username)
				.orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
		if (u.getRol() == null) {
			throw new UsernameNotFoundException("La cuenta no tiene rol asignado");
		}
		return new UsuarioPrincipal(u);
	}
}
