package com.dupfilecleaner.server.exception;

import org.springframework.http.HttpStatus;

/** İş kuralı hatası: hangi HTTP kodu ve hangi mesajla döneceğini taşır. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Oturum geçersiz, lütfen tekrar giriş yapın");
    }
}
