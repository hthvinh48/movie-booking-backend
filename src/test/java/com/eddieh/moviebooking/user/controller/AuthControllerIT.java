package com.eddieh.moviebooking.user.controller;

import com.eddieh.moviebooking.support.AbstractIntegrationTest;
import com.eddieh.moviebooking.user.dto.req.LoginRequest;
import com.eddieh.moviebooking.user.dto.req.RefreshTokenRequest;
import com.eddieh.moviebooking.user.dto.req.RegisterRequest;
import com.eddieh.moviebooking.user.dto.res.AuthResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AuthControllerIT extends AbstractIntegrationTest {
    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void authFlow_registerLoginMeRefreshLogout_success() throws Exception {
        String email = "it-user@example.com";
        String password = "Password123!";
    
        // 1. Register -> 201
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("IT-User@Example.COM", password, "Integration User"))))
                .andExpect(status().isCreated());

        // 2. Register trùng email -> 409
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(email, password, "Duplicate"))))
                .andExpect(status().isConflict());

        // 3. Gọi /me khi chưa login -> 401
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // 4. Login -> 200 + accessToken & refreshToken
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        AuthResponse tokens = objectMapper.readValue(
                loginRes.getResponse().getContentAsString(), AuthResponse.class);

        // 5. Gọi /me với accessToken -> 200
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokens.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"));

        // 6. Refresh -> 200 & token cũ không dùng lại được
        MvcResult refreshRes = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(tokens.refreshToken()))))
                .andExpect(status().isOk())
                .andReturn();

        AuthResponse rotatedTokens = objectMapper.readValue(
                refreshRes.getResponse().getContentAsString(), AuthResponse.class);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(tokens.refreshToken()))))
                .andExpect(status().isUnauthorized());

        // 7. Logout -> 204 & refresh token mới cũng bị revoke
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + rotatedTokens.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(rotatedTokens.refreshToken()))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(rotatedTokens.refreshToken()))))
                .andExpect(status().isUnauthorized());
    }
}