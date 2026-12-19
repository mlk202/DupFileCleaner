package com.dupfilecleaner.server.service;

import com.dupfilecleaner.server.dto.AuthResponse;
import com.dupfilecleaner.server.dto.LoginRequest;
import com.dupfilecleaner.server.dto.RegisterRequest;
import com.dupfilecleaner.server.entity.AuthToken;
import com.dupfilecleaner.server.entity.PasswordResetToken;
import com.dupfilecleaner.server.entity.User;
import com.dupfilecleaner.server.exception.ApiException;
import com.dupfilecleaner.server.repository.AuthTokenRepository;
import com.dupfilecleaner.server.repository.PasswordResetTokenRepository;
import com.dupfilecleaner.server.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

/**
 * Kayıt, giriş, çıkış, token doğrulama ve şifre sıfırlama iş mantığı.
 * Controller sadece isteği alır; kararları bu servis verir (katmanlı mimari).
 */
@Service
public class AuthService {

    /** Şifre sıfırlama bağlantısının geçerlilik süresi. */
    public static final int RESET_MINUTES = 30;
    /** Aynı hesaba bu süre içinde ikinci bir sıfırlama e-postası gönderilmez. */
    private static final Duration RESET_COOLDOWN = Duration.ofMinutes(2);

    private final UserRepository users;
    private final AuthTokenRepository tokens;
    private final PasswordResetTokenRepository resetTokens;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final SecureRandom random = new SecureRandom();

    // DEPENDENCY INJECTION: bağımlılıkları Spring kurucu (constructor) üzerinden verir.
    public AuthService(UserRepository users, AuthTokenRepository tokens, PasswordResetTokenRepository resetTokens,
                       PasswordEncoder passwordEncoder, EmailService emailService) {
        this.users = users;
        this.tokens = tokens;
        this.resetTokens = resetTokens;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu kullanıcı adı zaten alınmış");
        }
        String email = normalizeEmail(request.email());
        if (email != null && users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu e-posta adresiyle zaten bir hesap var");
        }
        User user = new User(username, passwordEncoder.encode(request.password()));
        user.setEmail(email);
        return issueToken(users.save(user));
    }

    /** Kullanıcı adı ya da e-postayla giriş. */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String login = request.username().trim();
        Optional<User> found = login.contains("@")
                ? users.findByEmailIgnoreCase(login)
                : users.findByUsernameIgnoreCase(login);
        User user = found
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,
                        "Kullanıcı adı/e-posta veya şifre hatalı"));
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

    /**
     * "Şifremi unuttum". Hesap olsun olmasın aynı cevap verilir; böylece bu form üzerinden
     * hangi e-postaların kayıtlı olduğu öğrenilemez.
     *
     * @param siteUrl sıfırlama bağlantısının başına eklenecek site adresi (https://...)
     */
    @Transactional
    public void requestPasswordReset(String email, String siteUrl) {
        Optional<User> found = users.findByEmailIgnoreCase(email.trim());
        if (found.isEmpty()) return;
        User user = found.get();
        if (resetTokens.existsByUserAndCreatedAtAfter(user, Instant.now().minus(RESET_COOLDOWN))) return;

        String token = randomHex();
        resetTokens.save(new PasswordResetToken(sha256(token), user,
                Instant.now().plus(Duration.ofMinutes(RESET_MINUTES))));
        String link = siteUrl + "/reset-password.html?token=" + token;
        emailService.sendPasswordReset(user.getEmail(), user.getUsername(), link, RESET_MINUTES);
    }

    /** E-postadaki bağlantıyla yeni şifre belirler; hesabın bütün oturumları kapanır. */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken reset = resetTokens.findById(sha256(token.trim()))
                .filter(t -> !t.isUsed() && t.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                        "Bağlantının süresi dolmuş ya da daha önce kullanılmış. Yeni bir bağlantı isteyin."));
        User user = reset.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
        resetTokens.deleteByUser(user);
        tokens.deleteByUser(user);
    }

    /** Hesaba e-posta ekler ya da e-postayı değiştirir. */
    @Transactional
    public User updateEmail(User user, String email) {
        String normalized = normalizeEmail(email);
        users.findByEmailIgnoreCase(normalized)
                .filter(other -> !other.getId().equals(user.getId()))
                .ifPresent(other -> {
                    throw new ApiException(HttpStatus.CONFLICT, "Bu e-posta adresiyle zaten bir hesap var");
                });
        User fresh = users.findById(user.getId()).orElseThrow(ApiException::unauthorized);
        fresh.setEmail(normalized);
        return users.save(fresh);
    }

    private AuthResponse issueToken(User user) {
        String token = randomHex();
        tokens.save(new AuthToken(token, user));
        return new AuthResponse(token, user.getUsername());
    }

    private String randomHex() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) return null;
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
