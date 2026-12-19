package com.dupfilecleaner.server.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Kayıt isteği. E-posta şifre sıfırlama için kullanılır. Site ve yeni uygulamalar e-postayı zorunlu
 * ister; eski uygulama sürümleri e-postasız kayıt olabilsin diye sunucuda boş bırakılabilir.
 */
public record RegisterRequest(
        @NotBlank(message = "Kullanıcı adı boş olamaz")
        @Size(min = 3, max = 40, message = "Kullanıcı adı 3-40 karakter olmalı")
        @Pattern(regexp = "^[A-Za-z0-9_.-]+$", message = "Kullanıcı adında sadece harf, rakam, _ . - kullanılabilir")
        String username,

        @Email(message = "Geçerli bir e-posta adresi yazın")
        @Size(max = 120, message = "E-posta adresi çok uzun")
        String email,

        @NotBlank(message = "Şifre boş olamaz")
        @Size(min = 6, max = 100, message = "Şifre en az 6 karakter olmalı")
        String password
) {
}
