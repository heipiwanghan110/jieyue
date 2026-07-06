package com.jieyue.ordercommission.user;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void userEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("未登录或登录已失效"));
    }

    @Test
    void nonAdminCannotListUsers() throws Exception {
        String token = loginAndGetToken("sales", "sales123");

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("仅管理员可管理用户"));
    }

    @Test
    void adminCanCreateAndUpdateUser() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        MvcResult createResult = mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "sales02",
                                  "password": "sales456",
                                  "displayName": "销售员二号",
                                  "role": "SALES",
                                  "salesGroup": "华南二组"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("sales02"))
                .andExpect(jsonPath("$.displayName").value("销售员二号"))
                .andExpect(jsonPath("$.role").value("SALES"))
                .andExpect(jsonPath("$.salesGroup").value("华南二组"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andReturn();

        Number userId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(put("/api/users/" + userId.longValue())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "password": "newpass789",
                                  "displayName": "销售员二号",
                                  "role": "SALES_LEAD",
                                  "assigneeName": "",
                                  "salesGroup": "华南二组"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SALES_LEAD"))
                .andExpect(jsonPath("$.salesGroup").value("华南二组"));

        mockMvc.perform(get("/api/users?salesGroup=华南二组")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].username").value("sales02"));
    }

    @Test
    void adminCanRevealPasswordAfterVerifyingOwnPassword() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(post("/api/users/2/reveal-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"adminPassword":"admin123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").value("sales123"));

        mockMvc.perform(post("/api/users/2/reveal-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"adminPassword":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("管理员密码错误"));
    }

    @Test
    void adminCanDisableAndEnableUser() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        MvcResult createResult = mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "temp_user",
                                  "password": "temp123",
                                  "displayName": "临时用户",
                                  "role": "SALES",
                                  "salesGroup": "JY"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Number userId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(patch("/api/users/" + userId.longValue() + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"enabled": false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.enabledLabel").value("禁用"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"temp_user","password":"temp123"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("账号已禁用"));

        mockMvc.perform(patch("/api/users/" + userId.longValue() + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"enabled": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"temp_user","password":"temp123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("temp_user"));
    }

    @Test
    void adminCannotDisableSelf() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(patch("/api/users/1/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"enabled": false}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("不能禁用当前登录账号"));
    }

    @Test
    void nonAdminRequiresSalesGroupAndDisplayName() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "sales03",
                                  "password": "sales456",
                                  "displayName": "销售员三号",
                                  "role": "SALES",
                                  "salesGroup": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("所属销售组为必填项"));

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "sales04",
                                  "password": "sales456",
                                  "displayName": "",
                                  "role": "WAREHOUSE",
                                  "salesGroup": "JY"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("显示名称为必填项"));
    }

    @Test
    void duplicateUsernameIsRejected() throws Exception {
        String token = loginAndGetToken("admin", "admin123");

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "sales",
                                  "password": "sales123",
                                  "displayName": "重复账号",
                                  "role": "SALES",
                                  "salesGroup": "JY"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("登录账号已存在"));
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }
}
