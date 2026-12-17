package com.dupfilecleaner.server.service;

import com.dupfilecleaner.server.dto.AuthRequest;
import com.dupfilecleaner.server.dto.AuthResponse;
import com.dupfilecleaner.server.entity.AuthToken;
import com.dupfilecleaner.server.entity.User;
import com.dupfilecleaner.server.exception.ApiException;
import com.dupfilecleaner.server.repository.AuthTokenRepository;
import com.dupfilecleaner.server.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Kayıt, giriş, çıkış ve token doğrulama iş mantığı.
 * Controller sadece isteği alır; kararları bu servis verir (katmanlı mimari).
 */
@Service
public class AuthService {

    private final UserRepository users;
    private final AuthTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    // DEPENDENCY INJECTION: bağımlılıkları Spring kurucu (constructor) üzerinden verir.
    public AuthService(UserRepository users, AuthTokenRepository tokens, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthResponse register(AuthRequest request) {
        String username = request.username().trim();
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu kullanıcı adı zaten alınmış");
        }
        User user = users.save(new User(username, passwordEncoder.encode(request.password())));
        return issueToken(user);
    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        User user = users.findByUsernameIgnoreCase(request.username().trim())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Kullanıcı adı veya şifre hatalı"));
        return issueToken(user);
    }

    @Transactional
    public void logout(String token) {
        if (token != null) tokens.deleteById(token);
    }

    @Transactional(readOnly = true)
    public Optional<User> findUserByToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        return tokens.findById(token).map(AuthToken::getUser);
    }

    private AuthResponse issueToken(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        tokens.save(new AuthToken(token, user));
        return new AuthResponse(token, user.getUsername());
    }
}
