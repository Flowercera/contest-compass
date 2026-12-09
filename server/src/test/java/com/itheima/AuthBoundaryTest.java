package com.itheima;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itheima.dto.StudentLoginDTO;
import com.itheima.mapper.AdminMapper;
import com.itheima.pojo.Admin;
import com.itheima.service.StudentAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthBoundaryTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private StudentAuthService studentAuthService;

    private String uniqueStudentEmail() {
        return "stu_" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    private String register(String email) throws Exception {
        String body = """
                {"email":"%s","code":"123456","password":"password123","nickname":"测试学生",
                 "major":"计算机科学与技术","grade":"大二"}
                """.formatted(email);
        MvcResult result = mockMvc.perform(post("/api/student/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    private String loginAdmin(String username, String password) throws Exception {
        String body = """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
        MvcResult result = mockMvc.perform(post("/api/admin/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.role").doesNotExist())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    private void createAdmin(String username, String rawPassword) {
        Admin admin = new Admin();
        admin.setUsername(username);
        admin.setPassword(new BCryptPasswordEncoder().encode(rawPassword));
        admin.setRealName("站长");
        admin.setRole(1);
        adminMapper.insert(admin);
    }

    @Test
    void student_can_register_and_login() throws Exception {
        String email = uniqueStudentEmail();
        register(email);

        String body = """
                {"email":"%s","password":"password123"}
                """.formatted(email);
        mockMvc.perform(post("/api/student/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    void wrong_code_rejected() throws Exception {
        String body = """
                {"email":"%s","code":"000000","password":"password123","nickname":"测试学生",
                 "major":"计算机科学与技术","grade":"大二"}
                """.formatted(uniqueStudentEmail());
        mockMvc.perform(post("/api/student/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("验证码错误"));
    }

    @Test
    void duplicate_email_rejected() throws Exception {
        String email = uniqueStudentEmail();
        register(email);
        String body = """
                {"email":"%s","code":"123456","password":"password123","nickname":"测试学生",
                 "major":"计算机科学与技术","grade":"大二"}
                """.formatted(email);
        mockMvc.perform(post("/api/student/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("邮箱已被注册"));
    }

    @Test
    void missing_major_rejected() throws Exception {
        String body = """
                {"email":"%s","code":"123456","password":"password123","nickname":"测试学生",
                 "major":"","grade":"大二"}
                """.formatted(uniqueStudentEmail());
        mockMvc.perform(post("/api/student/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("专业不能为空"));
    }

    @Test
    void email_code_returns_mock_for_new_email() throws Exception {
        String body = """
                {"email":"%s"}
                """.formatted(uniqueStudentEmail());
        mockMvc.perform(post("/api/student/email-code")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.mockCode").value("123456"));
    }

    @Test
    void email_normalized_for_login() throws Exception {
        String email = "norm_" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        register(email);

        // 大写邮箱可通过 DTO @Email 校验，由 service 统一转小写后匹配已注册账号
        String body = """
                {"email":"%s","password":"password123"}
                """.formatted(email.toUpperCase());
        mockMvc.perform(post("/api/student/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        // 首尾空格会在进入 service 前被 DTO 的 @Email 校验拦截（DTO 不在本次修改范围），
        // 因此直接调用 service 验证 normalizeEmail 的 trim 行为
        StudentLoginDTO dto = new StudentLoginDTO();
        dto.setEmail("  " + email.toUpperCase() + "  ");
        dto.setPassword("password123");
        Map<String, Object> result = studentAuthService.login(dto);
        assertNotNull(result.get("token"));
    }

    @Test
    void duplicate_email_case_insensitive_rejected() throws Exception {
        String email = uniqueStudentEmail();
        register(email);
        String body = """
                {"email":"%s","code":"123456","password":"password123","nickname":"测试学生",
                 "major":"计算机科学与技术","grade":"大二"}
                """.formatted(email.toUpperCase());
        mockMvc.perform(post("/api/student/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("邮箱已被注册"));
    }

    @Test
    void email_code_rejected_for_registered_email() throws Exception {
        String email = uniqueStudentEmail();
        register(email);
        String body = """
                {"email":"%s"}
                """.formatted(email);
        mockMvc.perform(post("/api/student/email-code")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("该邮箱已注册"));
    }

    @Test
    void student_token_cannot_call_admin_api() throws Exception {
        String token = register(uniqueStudentEmail());

        mockMvc.perform(get("/api/admin/competitions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void admin_token_cannot_call_student_api() throws Exception {
        String username = "admin_" + UUID.randomUUID().toString().substring(0, 6);
        createAdmin(username, "adminPass123");
        String token = loginAdmin(username, "adminPass123");

        mockMvc.perform(get("/api/student/favorites")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
