package com.dupfilecleaner.server.config;

import com.dupfilecleaner.server.entity.User;
import com.dupfilecleaner.server.exception.ApiException;
import com.dupfilecleaner.server.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Korumalı API isteklerinden ÖNCE çalışır.
 * "Authorization: Bearer <token>" başlığını kontrol eder; geçerliyse kullanıcıyı
 * isteğe ekler, değilse 401 hatası döner. Böylece her controller metodunda
 * ayrı ayrı oturum kontrolü yazmaya gerek kalmaz.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER = "currentUser";

    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;

        String token = extractToken(request);
        User user = authService.findUserByToken(token).orElseThrow(ApiException::unauthorized);
        request.setAttribute(CURRENT_USER, user);
        return true;
    }

    public static String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring("Bearer ".length()).trim();
        }
        return null;
    }
}
