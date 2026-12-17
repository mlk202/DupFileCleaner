package com.dupfilecleaner.server;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
}
