package com.dupfilecleaner.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** E-postadaki bağlantıyla yeni şifre belirleme. */
public record ResetPasswordRequest(
        @NotBlank(message = "Bağlantı geçersiz")
        String token,

        @NotBlank(message = "Şifre boş olamaz")
        @Size(min = 6, max = 100, message = "Şifre en az 6 karakter olmalı")
        String password
) {
}
