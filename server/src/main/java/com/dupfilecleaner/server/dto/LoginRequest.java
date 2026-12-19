package com.dupfilecleaner.server.dto;

import jakarta.validation.constraints.NotBlank;

/** Giriş isteği. "username" alanına kullanıcı adı ya da e-posta yazılabilir. */
public record LoginRequest(
        @NotBlank(message = "Kullanıcı adı veya e-posta boş olamaz")
        String username,

        @NotBlank(message = "Şifre boş olamaz")
        String password
) {
}
