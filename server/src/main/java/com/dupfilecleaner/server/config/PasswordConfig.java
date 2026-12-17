package com.dupfilecleaner.server.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Şifre hash'leyici ayrı bir ayar sınıfında tanımlanır.
 * (WebConfig içinde olsaydı: WebConfig -> AuthInterceptor -> AuthService -> PasswordEncoder -> WebConfig
 *  şeklinde döngüsel bir bağımlılık oluşur ve Spring uygulamayı başlatamazdı.)
 */
@Configuration
public class PasswordConfig {

    /** BCrypt: şifreleri tek yönlü ve tuzlu (salt) olarak hash'ler. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
