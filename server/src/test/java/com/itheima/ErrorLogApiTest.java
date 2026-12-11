package com.itheima;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.service.ErrorLogService;
import com.itheima.utils.JwtUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ErrorLogApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private ErrorLogService errorLogService;

    private String adminToken() {
        return jwtUtils.generateAdminToken(Map.of("adminId", 1L));
    }

    @Test
    void unauthenticated_request_rejected() throws Exception {
        mockMvc.perform(get("/api/admin/error-logs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void list_detail_and_read_flow() throws Exception {
        errorLogService.markAllRead();
        String msg = "boom-" + UUID.randomUUID();
        IllegalStateException failure = new IllegalStateException(msg);
        errorLogService.record(failure, "GET", "/api/test/boom", 500);

        String token = adminToken();

        MvcResult listResult = mockMvc.perform(get("/api/admin/error-logs")
                        .header("Authorization", "Bearer " + token)
                        .param("keyword", msg))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.rows[0].stackTrace").doesNotExist())
                .andReturn();

        JsonNode row = objectMapper.readTree(listResult.getResponse().getContentAsString())
                .path("data").path("rows").get(0);
        long id = row.path("id").asLong();

        mockMvc.perform(get("/api/admin/error-logs/unread-count")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(1));

        mockMvc.perform(get("/api/admin/error-logs/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.message").value(msg))
                .andExpect(jsonPath("$.data.stackTrace", containsString("IllegalStateException")));

        mockMvc.perform(put("/api/admin/error-logs/" + id + "/read")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1));

        mockMvc.perform(get("/api/admin/error-logs/unread-count")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data").value(0));

        errorLogService.record(failure, "GET", "/api/test/boom", 500);

        mockMvc.perform(get("/api/admin/error-logs/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.occurrenceCount").value(2))
                .andExpect(jsonPath("$.data.isRead").value(false));

        mockMvc.perform(put("/api/admin/error-logs/read-all")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1));

        mockMvc.perform(get("/api/admin/error-logs/unread-count")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data").value(0));
    }

    @Test
    void client_errors_are_not_recorded() throws Exception {
        errorLogService.markAllRead();
        String token = adminToken();

        mockMvc.perform(get("/api/admin/error-logs/not-a-number")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/public/definitely-not-a-route"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        assertEquals(0, errorLogService.unreadCount());
    }
}
