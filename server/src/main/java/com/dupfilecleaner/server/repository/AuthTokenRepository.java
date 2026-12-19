package com.dupfilecleaner.server.repository;

import com.dupfilecleaner.server.entity.AuthToken;
import com.dupfilecleaner.server.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthTokenRepository extends JpaRepository<AuthToken, String> {

    /** Şifre değişince kullanıcının bütün oturumlarını kapatmak için. */
    void deleteByUser(User user);
}
