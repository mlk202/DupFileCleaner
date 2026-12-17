package com.dupfilecleaner.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Kayıt ve giriş isteği. Doğrulama kuralları anotasyonlarla tanımlı. */
public record AuthRequest(
        @NotBlank(message = "Kullanıcı adı boş olamaz")
        @Size(min = 3, max = 40, message = "Kullanıcı adı 3-40 karakter olmalı")
        @Pattern(regexp = "^[A-Za-z0-9_.-]+$", message = "Kullanıcı adında sadece harf, rakam, _ . - kullanılabilir")
        String username,

        @NotBlank(message = "Şifre boş olamaz")
        @Size(min = 6, max = 100, message = "Şifre en az 6 karakter olmalı")
        String password
) {
}
