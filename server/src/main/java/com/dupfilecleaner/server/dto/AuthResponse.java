package com.dupfilecleaner.server.dto;

/** Başarılı giriş/kayıt cevabı: istemci bu token'ı sonraki isteklerde gönderir. */
public record AuthResponse(String token, String username) {
}
