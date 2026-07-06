package com.jieyue.ordercommission.auth;

import com.jieyue.ordercommission.user.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void loginWithValidAdminCredentialsReturnsTokenUserAndMenus() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"admin123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.displayName").value("管理员"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.roleLabel").value("管理员"))
                .andExpect(jsonPath("$.menus", hasSize(5)))
                .andExpect(jsonPath("$.menus[0].key").value("dashboard"))
                .andExpect(jsonPath("$.menus[1].key").value("orders"))
                .andExpect(jsonPath("$.menus[1].children[0].key").value("order-lines"))
                .andExpect(jsonPath("$.menus[1].children[1].key").value("no-order-deliveries"))
                .andExpect(jsonPath("$.menus[1].children[2].key").value("invoice-infos"))
                .andExpect(jsonPath("$.menus[2].key").value("master-data"))
                .andExpect(jsonPath("$.menus[2].children[0].key").value("sku"))
                .andExpect(jsonPath("$.menus[2].children[3].key").value("sales-group-infos"))
                .andExpect(jsonPath("$.menus[3].key").value("operation-logs"))
                .andExpect(jsonPath("$.menus[4].key").value("users"));
    }

    @Test
    void loginWithInvalidCredentialsIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
    }

    @Test
    void unauthenticatedBusinessApiAccessIsRejected() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("未登录或登录已失效"));
    }

    @Test
    void currentUserEndpointReturnsLoggedInUser() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.menus", hasSize(5)));
    }

    @Test
    void logoutInvalidatesToken() throws Exception {
        String token = loginAndGetToken("sales", "sales123");

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("已退出登录"));

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void salesUserSeesLimitedMenus() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"sales","password":"sales123"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SALES"))
                .andExpect(jsonPath("$.salesGroup").value("JY"))
                .andExpect(jsonPath("$.menus", hasSize(3)))
                .andExpect(jsonPath("$.menus[0].key").value("dashboard"))
                .andExpect(jsonPath("$.menus[1].key").value("orders"))
                .andExpect(jsonPath("$.menus[1].children[0].key").value("order-lines"))
                .andExpect(jsonPath("$.menus[1].children[1].key").value("no-order-deliveries"))
                .andExpect(jsonPath("$.menus[1].children[2].key").value("invoice-infos"))
                .andExpect(jsonPath("$.menus[2].key").value("master-data"))
                .andExpect(jsonPath("$.menus[2].children[0].key").value("sku"))
                .andExpect(jsonPath("$.menus[2].children[1].key").value("customers"))
                .andExpect(jsonPath("$.menus[2].children[2].key").value("sales-group-infos"));
    }

    @Test
    void seededUsersStorePasswordsEncrypted() {
        var admin = userAccountRepository.findByUsername("admin").orElseThrow();
        var sales = userAccountRepository.findByUsername("sales").orElseThrow();

        assertThat(admin.getPasswordHash()).isNotEqualTo("admin123");
        assertThat(sales.getPasswordHash()).isNotEqualTo("sales123");
        assertThat(passwordEncoder.matches("admin123", admin.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("sales123", sales.getPasswordHash())).isTrue();
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();

        return com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(), "$.token");
    }
}
