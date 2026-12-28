package com.ferrek27.security;

import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
    public UserDetails loadUserByUsername(String identificador) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByUsuarioOrCorreo(identificador, identificador)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + identificador));

        return User.builder()
                .username(usuario.getUsuario())
                .password(usuario.getContrasena())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())))
                .disabled(!Boolean.TRUE.equals(usuario.getEstado()))
                .build();
    }
}
