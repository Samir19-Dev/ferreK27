package com.ferrek27.security;

import com.ferrek27.exception.BusinessException;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Politica unica de contrasenas. Se aplica al crear usuarios, al restablecer
 * una contrasena desde administracion y al cambio voluntario u obligatorio
 * desde la sesion del propio usuario.
 */
public final class PasswordPolicy {

    public static final int LONGITUD_MINIMA = 10;
    public static final int BYTES_MAXIMOS = 72;

    private static final Pattern MAYUSCULA = Pattern.compile(".*[A-Z].*");
    private static final Pattern MINUSCULA = Pattern.compile(".*[a-z].*");
    private static final Pattern DIGITO = Pattern.compile(".*\\d.*");
    private static final Pattern SIMBOLO = Pattern.compile(".*[^A-Za-z0-9].*");

    private PasswordPolicy() {
    }

    public static void validar(String contrasena) {
        if (contrasena == null || contrasena.isBlank()) {
            throw new BusinessException("La contrasena es obligatoria");
        }
        if (contrasena.length() < LONGITUD_MINIMA) {
            throw new BusinessException("La contrasena debe tener al menos " + LONGITUD_MINIMA + " caracteres");
        }
        if (contrasena.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS) {
            throw new BusinessException("La contrasena no puede superar los " + BYTES_MAXIMOS + " bytes");
        }
        if (!MAYUSCULA.matcher(contrasena).matches()
                || !MINUSCULA.matcher(contrasena).matches()
                || !DIGITO.matcher(contrasena).matches()
                || !SIMBOLO.matcher(contrasena).matches()) {
            throw new BusinessException(
                    "La contrasena debe incluir al menos una mayuscula, una minuscula, un numero y un simbolo");
        }
    }
}
