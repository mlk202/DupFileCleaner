package com.dupfilecleaner.server.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Tüm hataları tek bir yerde yakalayıp istemciye aynı formatta döndürür:
 *   { "error": "açıklama" }
 * Böylece her controller'da try/catch yazmak gerekmez.
 */
// Sadece API (RestController) hatalarını yakalar; olmayan bir sayfaya girilirse
// JSON yerine static/error/404.html sayfası gösterilir.
@RestControllerAdvice(annotations = RestController.class)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> handleApi(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(f -> f.getDefaultMessage())
                .orElse("Geçersiz istek");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleBadJson(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "İstek gövdesi okunamadı"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleOther(Exception e) {
        // Spring'in kendi hataları (404 sayfa bulunamadı, 405 yanlış metod...) kendi kodlarıyla dönsün
        if (e instanceof ErrorResponse springError) {
            return ResponseEntity.status(springError.getStatusCode())
                    .body(Map.of("error", "İstek işlenemedi (" + springError.getStatusCode().value() + ")"));
        }
        log.error("Beklenmeyen hata", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Beklenmeyen bir sunucu hatası oluştu"));
    }
}
