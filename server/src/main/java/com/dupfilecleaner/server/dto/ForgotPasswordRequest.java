package com.dupfilecleaner.server.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** "Şifremi unuttum": sıfırlama bağlantısının gönderileceği e-posta. */
public record ForgotPasswordRequest(
        @NotBlank(message = "E-posta adresini yazın")
        @Email(message = "Geçerli bir e-posta adresi yazın")
        String email
) {
}
