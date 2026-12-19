package com.dupfilecleaner.server.repository;

import com.dupfilecleaner.server.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * REPOSITORY deseni.
 * Veritabanı erişimini soyutlar. SQL yazmıyoruz; Spring Data metod
 * adından sorguyu kendisi üretir (findByUsernameIgnoreCase -> WHERE lower(username)=lower(?)).
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
