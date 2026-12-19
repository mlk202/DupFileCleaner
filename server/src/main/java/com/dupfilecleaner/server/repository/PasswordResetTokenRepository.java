package com.dupfilecleaner.server.repository;

import com.dupfilecleaner.server.entity.PasswordResetToken;
import com.dupfilecleaner.server.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, String> {

    /** Aynı kullanıcıya kısa aralıklarla üst üste e-posta göndermemek için. */
    boolean existsByUserAndCreatedAtAfter(User user, Instant since);

    /** Şifre değişince kullanıcının kullanılmamış eski bağlantılarını geçersiz kılmak için. */
    void deleteByUser(User user);
}
