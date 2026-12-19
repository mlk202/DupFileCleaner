package com.dupfilecleaner.core.api;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;

/**
 * Sitenin REST API'si ile konuşan istemci.
 * Masaüstü ve Android uygulamaları aynı sınıfı kullanır.
 * Java'nın kendi HttpURLConnection sınıfıyla yazıldı; dış kütüphane yok.
 *
 * NOT: Bu metodlar ağ isteği yaptığı için arayüz thread'inde çağrılmamalıdır.
 */
public class ApiClient {

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final int TIMEOUT_MS = 60_000; // ücretsiz sunucular uykudan uyanırken yavaş olabilir

    private final String baseUrl;

    public ApiClient(String baseUrl) {
        String url = baseUrl.trim();
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        this.baseUrl = url;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public Session register(String username, String password) throws ApiException {
        String body = new Json().put("username", username).put("password", password).toString();
        String response = request("POST", "/api/auth/register", body, null);
        return new Session(Json.readString(response, "username"), Json.readString(response, "token"));
    }

    /** E-postayla kayıt: şifre unutulursa sıfırlama bağlantısı bu adrese gider. */
    public Session register(String username, String email, String password) throws ApiException {
        String body = new Json().put("username", username).put("email", email).put("password", password).toString();
        String response = request("POST", "/api/auth/register", body, null);
        return new Session(Json.readString(response, "username"), Json.readString(response, "token"));
    }

    /** @param username kullanıcı adı ya da e-posta */
    public Session login(String username, String password) throws ApiException {
        String body = new Json().put("username", username).put("password", password).toString();
        String response = request("POST", "/api/auth/login", body, null);
        return new Session(Json.readString(response, "username"), Json.readString(response, "token"));
    }

    /** Oturum gerektirmeyen basit bir GET isteği; cevabın gövdesini döndürür. */
    public String get(String path) throws ApiException {
        return request("GET", path, null, null);
    }

    public void sendReport(Session session, ScanReport report) throws ApiException {
        request("POST", "/api/reports", report.toJson(), session.getToken());
    }

    private String request(String method, String path, String body, String token) throws ApiException {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(baseUrl + path).openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            if (token != null) {
                conn.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                OutputStream out = conn.getOutputStream();
                try {
                    out.write(body.getBytes(UTF8));
                } finally {
                    out.close();
                }
            }

            int status = conn.getResponseCode();
            InputStream in = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String response = in == null ? "" : readAll(in);

            if (status >= 400) {
                String error = Json.readString(response, "error");
                throw new ApiException(error != null ? error : "Sunucu hatası (" + status + ")", status);
            }
            return response;
        } catch (IOException e) {
            throw new ApiException("Sunucuya bağlanılamadı: " + e.getMessage(), e);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = in.read(chunk)) != -1) buf.write(chunk, 0, n);
            return new String(buf.toByteArray(), UTF8);
        } finally {
            in.close();
        }
    }
}
