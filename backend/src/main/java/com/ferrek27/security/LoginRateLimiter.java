package com.ferrek27.security;

import com.ferrek27.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite simple en memoria de intentos fallidos por IP.
 * El bloqueo por cuenta se controla ademas en la tabla usuarios.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_FALLOS_POR_IP = 100;
    private static final Duration VENTANA = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> fallosPorIp = new ConcurrentHashMap<>();

    public void verificarPermitido(String ip) {
        Deque<Instant> fallos = fallosPorIp.get(ip);
        if (fallos == null) {
            return;
        }
        synchronized (fallos) {
            limpiarVentana(fallos);
            if (fallos.size() >= MAX_FALLOS_POR_IP) {
                throw new TooManyRequestsException("Demasiados intentos fallidos. Intente mas tarde.");
            }
        }
    }

    public void registrarFallo(String ip) {
        Deque<Instant> fallos = fallosPorIp.computeIfAbsent(ip, clave -> new ArrayDeque<>());
        synchronized (fallos) {
            limpiarVentana(fallos);
            fallos.addLast(Instant.now());
        }
    }

    public void limpiar(String ip) {
        fallosPorIp.remove(ip);
    }

    private void limpiarVentana(Deque<Instant> fallos) {
        Instant limite = Instant.now().minus(VENTANA);
        while (!fallos.isEmpty() && fallos.peekFirst().isBefore(limite)) {
            fallos.pollFirst();
        }
    }
}
