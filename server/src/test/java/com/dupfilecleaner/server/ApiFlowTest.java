package com.dupfilecleaner.server;

import com.dupfilecleaner.server.service.EmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Entegrasyon testi: gerçek Spring uygulamasını (bellekte veritabanıyla) ayağa kaldırır
 * ve kayıt -> rapor gönderme -> istatistik okuma akışını uçtan uca dener.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:testdb")
@AutoConfigureMockMvc
class ApiFlowTest {

    @Autowired
    private MockMvc mvc;

    /** Testte gerçek e-posta gönderilmez; gönderilecek bağlantıyı yakalarız. */
    @MockBean
    private EmailService emailService;

    @Test
    void registerSendReportAndReadStats() throws Exception {
        MvcResult reg = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ayse\",\"password\":\"gizli123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String token = reg.getResponse().getContentAsString().replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");

        mvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deviceName\":\"Laptop\",\"platform\":\"windows\",\"scannedFiles\":1000,"
                                + "\"duplicateGroups\":5,\"duplicateFiles\":8,\"deletedFiles\":8,"
                                + "\"freedBytes\":5000000,\"durationMs\":1200}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deviceName\":\"Telefon\",\"platform\":\"ANDROID\",\"deletedFiles\":2,\"freedBytes\":1000}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalScans").value(2))
                .andExpect(jsonPath("$.totalDeletedFiles").value(10))
                .andExpect(jsonPath("$.totalFreedBytes").value(5001000))
                .andExpect(jsonPath("$.devices", hasSize(2)))
                .andExpect(jsonPath("$.devices[0].platform").value("WINDOWS"));
    }

    @Test
    void rejectsRequestsWithoutToken() throws Exception {
        mvc.perform(get("/api/stats")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/stats").header("Authorization", "Bearer sahte"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsWrongPasswordAndDuplicateUser() throws Exception {
        String body = "{\"username\":\"mehmet\",\"password\":\"sifre123\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"mehmet\",\"password\":\"yanlis99\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void validatesInput() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void registerWithEmailAndLoginWithEmail() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"zeynep\",\"email\":\"Zeynep@Ornek.com\",\"password\":\"sifre123\"}"))
                .andExpect(status().isCreated());
        // Aynı e-postayla ikinci hesap açılamaz
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"zeynep2\",\"email\":\"zeynep@ornek.com\",\"password\":\"sifre123\"}"))
                .andExpect(status().isConflict());
        // Kullanıcı adı yerine e-postayla giriş
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"zeynep@ornek.com\",\"password\":\"sifre123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("zeynep"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ali\",\"email\":\"yanlis-adres\",\"password\":\"sifre123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void forgotAndResetPassword() throws Exception {
        MvcResult reg = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"elif\",\"email\":\"elif@ornek.com\",\"password\":\"eski123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String oldToken = reg.getResponse().getContentAsString().replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");

        // Kayıtlı olmayan e-postaya da aynı cevap verilir ama e-posta gönderilmez
        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"yok@ornek.com\"}"))
                .andExpect(status().isOk());
        verify(emailService, never()).sendPasswordReset(eq("yok@ornek.com"), anyString(), anyString(), anyInt());

        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"elif@ornek.com\"}"))
                .andExpect(status().isOk());
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordReset(eq("elif@ornek.com"), eq("elif"), link.capture(), anyInt());
        String resetToken = link.getValue().replaceAll(".*token=", "");

        mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"password\":\"yeni456\"}"))
                .andExpect(status().isOk());
        // Bağlantı ikinci kez kullanılamaz
        mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"password\":\"baska789\"}"))
                .andExpect(status().isBadRequest());
        // Eski şifre ve eski oturum geçersiz, yeni şifre çalışıyor
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"elif\",\"password\":\"eski123\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + oldToken))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"elif\",\"password\":\"yeni456\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void oldAccountCanAddEmail() throws Exception {
        MvcResult reg = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"kemal\",\"password\":\"sifre123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String token = reg.getResponse().getContentAsString().replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
        mvc.perform(put("/api/me/email").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"kemal@ornek.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("kemal@ornek.com"));
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.email").value("kemal@ornek.com"));
    }
}
