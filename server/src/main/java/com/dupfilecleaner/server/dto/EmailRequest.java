package com.dupfilecleaner.server.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Eski hesaplara e-posta eklemek ya da e-postayı değiştirmek için. */
public record EmailRequest(
        @NotBlank(message = "E-posta adresini yazın")
        @Email(message = "Geçerli bir e-posta adresi yazın")
        @Size(max = 120, message = "E-posta adresi çok uzun")
        String email
) {
}
