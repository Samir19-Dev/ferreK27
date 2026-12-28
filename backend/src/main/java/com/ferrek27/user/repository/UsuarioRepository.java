package com.ferrek27.user.repository;

import com.ferrek27.user.Rol;
import com.ferrek27.user.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsuario(String usuario);

    Optional<Usuario> findByCorreo(String correo);

    Optional<Usuario> findByUsuarioOrCorreo(String usuario, String correo);

    boolean existsByUsuario(String usuario);

    boolean existsByCorreo(String correo);

    List<Usuario> findAllByOrderByNombreAsc();

    List<Usuario> findByRolOrderByNombreAsc(Rol rol);

    long countByRolAndEstadoTrue(Rol rol);
}
