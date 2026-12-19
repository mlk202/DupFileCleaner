package com.dupfilecleaner.server.controller;

import com.dupfilecleaner.server.config.AuthInterceptor;
import com.dupfilecleaner.server.dto.AuthResponse;
import com.dupfilecleaner.server.dto.EmailRequest;
import com.dupfilecleaner.server.dto.ForgotPasswordRequest;
import com.dupfilecleaner.server.dto.LoginRequest;
import com.dupfilecleaner.server.dto.MessageResponse;
import com.dupfilecleaner.server.dto.RegisterRequest;
import com.dupfilecleaner.server.dto.ResetPasswordRequest;
import com.dupfilecleaner.server.dto.UserResponse;
import com.dupfilecleaner.server.entity.User;
import com.dupfilecleaner.server.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Kayıt / giriş / çıkış / şifre sıfırlama uç noktaları. */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        authService.logout(AuthInterceptor.extractToken(request));
    }

    /** Hesap olsun olmasın aynı cevap döner (hangi e-postaların kayıtlı olduğu öğrenilemesin). */
    @PostMapping("/auth/forgot-password")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        String siteUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        authService.requestPasswordReset(request.email(), siteUrl);
        return new MessageResponse("Bu e-posta adresine kayıtlı bir hesap varsa şifre sıfırlama bağlantısı gönderildi. "
                + "Gelen kutunu (ve spam klasörünü) kontrol et.");
    }

    @PostMapping("/auth/reset-password")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.password());
        return new MessageResponse("Şifren değiştirildi. Yeni şifrenle giriş yapabilirsin.");
    }

    @GetMapping("/me")
    public UserResponse me(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user) {
        return new UserResponse(user.getUsername(), user.getEmail(), user.getCreatedAt());
    }

    @PutMapping("/me/email")
    public UserResponse updateEmail(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user,
                                    @Valid @RequestBody EmailRequest request) {
        User saved = authService.updateEmail(user, request.email());
        return new UserResponse(saved.getUsername(), saved.getEmail(), saved.getCreatedAt());
    }
}
