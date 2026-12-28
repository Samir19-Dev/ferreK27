package com.ferrek27.config;

import com.ferrek27.categoria.entity.Categoria;
import com.ferrek27.categoria.repository.CategoriaRepository;
import com.ferrek27.configuracion.entity.Configuracion;
import com.ferrek27.configuracion.repository.ConfiguracionRepository;
import com.ferrek27.user.Rol;
import com.ferrek27.user.entity.Usuario;
import com.ferrek27.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.nombre}")
    private String adminNombre;

    @Value("${app.admin.correo}")
    private String adminCorreo;

    @Value("${app.admin.usuario}")
    private String adminUsuario;

    @Value("${app.admin.contrasena}")
    private String adminContrasena;

    @Value("${app.security.forzar-cambio-inicial:true}")
    private boolean forzarCambioInicial;

    @Override
    public void run(String... args) {
        crearAdministrador();
        crearConfiguracion();
        crearCategorias();
    }

    private void crearAdministrador() {
        boolean existe = usuarioRepository.existsByUsuario(adminUsuario)
                || usuarioRepository.existsByCorreo(adminCorreo);
        if (existe) {
            return;
        }
        Usuario admin = Usuario.builder()
                .nombre(adminNombre)
                .correo(adminCorreo)
                .usuario(adminUsuario)
                .contrasena(passwordEncoder.encode(adminContrasena))
                .rol(Rol.ADMIN)
                .estado(true)
                .debeCambiarContrasena(forzarCambioInicial)
                .build();
        usuarioRepository.save(admin);
    }

    private void crearConfiguracion() {
        if (configuracionRepository.count() > 0) {
            return;
        }
        Configuracion configuracion = Configuracion.builder()
                .nombre("FerreK27")
                .nit("900000000-1")
                .direccion("Calle Principal # 123")
                .telefono("300 000 0000")
                .correo("contacto@ferrek27.com")
                .mensajeComprobante("Gracias por su compra. Vuelva pronto.")
                .impuestoPorDefecto(BigDecimal.ZERO)
                .build();
        configuracionRepository.save(configuracion);
    }

    private void crearCategorias() {
        if (categoriaRepository.count() > 0) {
            return;
        }
        List<String> nombres = List.of(
                "Herramientas", "Tornilleria", "Pinturas", "Electricos",
                "Plomeria", "Construccion", "Seguridad", "Adhesivos");
        for (String nombre : nombres) {
            categoriaRepository.save(Categoria.builder()
                    .nombre(nombre)
                    .descripcion("Categoria " + nombre.toLowerCase())
                    .estado(true)
                    .build());
        }
    }
}
