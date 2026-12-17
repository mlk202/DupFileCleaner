package com.dupfilecleaner.core.api;

/** Sunucuyla iletişimde oluşan hata (kullanıcıya gösterilebilir mesajla). */
public class ApiException extends Exception {

    private final int status;

    public ApiException(String message, int status) {
        super(message);
        this.status = status;
    }

    public ApiException(String message, Throwable cause) {
        super(message, cause);
        this.status = -1;
    }

    /** HTTP durum kodu; bağlantı kurulamadıysa -1. */
    public int getStatus() {
        return status;
    }
}
