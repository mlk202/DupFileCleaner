package com.dupfilecleaner.server.repository;

import com.dupfilecleaner.server.entity.AuthToken;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthTokenRepository extends JpaRepository<AuthToken, String> {
}
