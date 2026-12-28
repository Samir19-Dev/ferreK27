package com.ferrek27.auth.controller;

import com.ferrek27.auth.dto.CambiarContrasenaRequest;
import com.ferrek27.auth.dto.LoginRequest;
import com.ferrek27.auth.dto.LoginResponse;
import com.ferrek27.auth.service.AuthService;
import com.ferrek27.exception.InvalidRefreshTokenException;
import com.ferrek27.security.SecurityUtils;
import com.ferrek27.user.dto.UsuarioDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticacion")
public class AuthController {

    static final String REFRESH_COOKIE = "ferrek27_refresh";

    private final AuthService authService;

    @Value("${app.jwt.refresh-expiration-days:7}")
    private long refreshExpirationDays;

    @Value("${app.jwt.refresh-cookie-secure:false}")
    private boolean refreshCookieSecure;

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesion con usuario o correo")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                               HttpServletRequest httpRequest) {
        AuthService.LoginResult resultado = authService.login(request, ipCliente(httpRequest));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieRefresh(resultado.refreshToken()).toString())
                .body(resultado.response());
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar el access token usando el refresh token en cookie")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }
        AuthService.LoginResult resultado = authService.refresh(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieRefresh(resultado.refreshToken()).toString())
                .body(resultado.response());
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesion")
    public ResponseEntity<Map<String, String>> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieRefresh("", Duration.ZERO).toString())
                .body(Map.of("mensaje", "Sesion cerrada"));
    }

    @PostMapping("/cambiar-contrasena")
    @Operation(summary = "Cambiar la contrasena del usuario autenticado")
    public ResponseEntity<LoginResponse> cambiarContrasena(
            @Valid @RequestBody CambiarContrasenaRequest request) {
        AuthService.LoginResult resultado = authService.cambiarContrasena(
                request.getContrasenaActual(), request.getContrasenaNueva());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieRefresh(resultado.refreshToken()).toString())
                .body(resultado.response());
    }

    @GetMapping("/perfil")
    @Operation(summary = "Obtener el perfil del usuario autenticado")
    public ResponseEntity<UsuarioDTO> perfil() {
        return SecurityUtils.currentUsername()
                .map(name -> ResponseEntity.ok(authService.perfil(name)))
                .orElseGet(() -> ResponseEntity.status(401).build());
    }

    private ResponseCookie cookieRefresh(String valor) {
        return cookieRefresh(valor, Duration.ofDays(refreshExpirationDays));
    }

    private ResponseCookie cookieRefresh(String valor, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, valor)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(maxAge)
                .build();
    }

    private String ipCliente(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String real = request.getHeader("X-Real-IP");
        if (real != null && !real.isBlank()) {
            return real;
        }
        return request.getRemoteAddr();
    }
}
