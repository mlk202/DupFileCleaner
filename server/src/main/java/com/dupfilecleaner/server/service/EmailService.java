package com.dupfilecleaner.server.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * E-posta gönderir (şimdilik sadece şifre sıfırlama).
 *
 * SMTP yerine Brevo'nun HTTPS API'si kullanılır: Render'ın ücretsiz planı SMTP portlarını
 * (25, 465, 587) engellediği için klasik e-posta gönderimi orada çalışmaz.
 *
 * Ayarlar ortam değişkenlerinden gelir (anahtar hiçbir dosyaya yazılmaz):
 *   BREVO_API_KEY  Brevo panelindeki API anahtarı
 *   MAIL_FROM      Brevo'da doğrulanmış gönderen adresi
 * Anahtar yoksa (yerel geliştirme, testler) e-posta gönderilmez; bağlantı sunucu kaydına yazılır.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";

    private final String apiKey;
    private final String fromAddress;
    private final String fromName;
    private final RestClient http = RestClient.create();

    public EmailService(@Value("${app.mail.brevo-api-key:}") String apiKey,
                        @Value("${app.mail.from:}") String fromAddress,
                        @Value("${app.mail.from-name:DupFileCleaner}") String fromName) {
        this.apiKey = apiKey;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
    }

    public boolean isConfigured() {
        return !apiKey.isBlank() && !fromAddress.isBlank();
    }

    public void sendPasswordReset(String to, String username, String link, int minutes) {
        String subject = "DupFileCleaner şifre sıfırlama";
        String text = "Merhaba " + username + ",\n\n"
                + "DupFileCleaner hesabın için şifre sıfırlama isteği aldık. Yeni şifre belirlemek için bu bağlantıyı aç:\n"
                + link + "\n\n"
                + "Bağlantı " + minutes + " dakika geçerlidir ve bir kez kullanılabilir.\n"
                + "Bu isteği sen yapmadıysan bu e-postayı yok sayabilirsin; şifren değişmez.\n";
        String html = "<p>Merhaba " + escape(username) + ",</p>"
                + "<p>DupFileCleaner hesabın için şifre sıfırlama isteği aldık. Yeni şifre belirlemek için aşağıdaki düğmeye bas:</p>"
                + "<p><a href=\"" + escape(link) + "\" style=\"display:inline-block;padding:12px 20px;background:#2457f5;"
                + "color:#ffffff;text-decoration:none;border-radius:8px;font-weight:600\">Yeni şifre belirle</a></p>"
                + "<p>Düğme çalışmazsa bu adresi tarayıcına yapıştır:<br>" + escape(link) + "</p>"
                + "<p>Bağlantı " + minutes + " dakika geçerlidir ve bir kez kullanılabilir. "
                + "Bu isteği sen yapmadıysan bu e-postayı yok sayabilirsin; şifren değişmez.</p>";
        send(to, subject, text, html);
    }

    private void send(String to, String subject, String text, String html) {
        if (!isConfigured()) {
            log.warn("E-posta ayarlı değil (BREVO_API_KEY / MAIL_FROM). {} adresine gidecek e-posta:\n{}", to, text);
            return;
        }
        Map<String, Object> body = Map.of(
                "sender", Map.of("name", fromName, "email", fromAddress),
                "to", List.of(Map.of("email", to)),
                "subject", subject,
                "textContent", text,
                "htmlContent", html);
        try {
            http.post()
                    .uri(BREVO_URL)
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            // Kullanıcıya ayrıntı gösterilmez; sebep sunucu kaydında görünür
            log.error("E-posta gönderilemedi ({}): {}", to, e.getMessage());
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
