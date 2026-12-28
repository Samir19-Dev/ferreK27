package com.ferrek27.auth.service;

import com.ferrek27.auth.entity.RefreshToken;
import com.ferrek27.auth.repository.RefreshTokenRepository;
import com.ferrek27.user.entity.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

/**
 * Gestiona los refresh tokens rotativos. Solo se guarda el hash SHA-256 del
 * token, nunca el valor en claro. Al detectar el reuso de un token ya revocado
 * se invalida toda la familia del usuario.
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int BYTES_TOKEN = 32;

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.jwt.refresh-expiration-days:7}")
    private long refreshExpirationDays;

    public record Rotado(Usuario usuario, String tokenPlano) {
    }

    @Transactional
    public String crear(Usuario usuario) {
        refreshTokenRepository.eliminarExpirados(LocalDateTime.now());
        return guardar(usuario);
    }

    /**
     * Valida y rota el token presentado. Devuelve vacio si el token no existe
     * o no es vigente. Si existia pero ya fue revocado o expiro se asume reuso
     * y se revocan todos los tokens del usuario; el metodo no lanza excepcion
     * para que esa revocacion se confirme en la transaccion.
     */
    @Transactional
    public Optional<Rotado> rotar(String tokenPlano) {
        if (tokenPlano == null || tokenPlano.isBlank()) {
            return Optional.empty();
        }
        Optional<RefreshToken> encontrado = refreshTokenRepository.findByTokenHash(hash(tokenPlano));
        if (encontrado.isEmpty()) {
            return Optional.empty();
        }
        RefreshToken actual = encontrado.get();
        Usuario usuario = actual.getUsuario();
        if (!actual.estaVigente()) {
            refreshTokenRepository.revocarTodos(usuario.getId());
            return Optional.empty();
        }
        actual.setRevocado(true);
        refreshTokenRepository.save(actual);
        return Optional.of(new Rotado(usuario, guardar(usuario)));
    }

    @Transactional
    public void revocarTodos(Long usuarioId) {
        refreshTokenRepository.revocarTodos(usuarioId);
    }

    /** Revoca toda la familia asociada al token presentado, si existe. */
    @Transactional
    public void revocarPorToken(String tokenPlano) {
        if (tokenPlano == null || tokenPlano.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(hash(tokenPlano))
                .ifPresent(token -> refreshTokenRepository.revocarTodos(token.getUsuario().getId()));
    }

    private String guardar(Usuario usuario) {
        String plano = generarToken();
        RefreshToken token = RefreshToken.builder()
                .usuario(usuario)
                .tokenHash(hash(plano))
                .expira(LocalDateTime.now().plusDays(refreshExpirationDays))
                .revocado(false)
                .build();
        refreshTokenRepository.save(token);
        return plano;
    }

    private String generarToken() {
        byte[] bytes = new byte[BYTES_TOKEN];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String valor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] resultado = digest.digest(valor.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(resultado.length * 2);
            for (byte b : resultado) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no disponible", ex);
        }
    }
}
