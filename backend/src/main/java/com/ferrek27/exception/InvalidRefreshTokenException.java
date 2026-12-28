package com.ferrek27.exception;

public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("Sesion expirada. Inicie sesion de nuevo.");
    }
}
