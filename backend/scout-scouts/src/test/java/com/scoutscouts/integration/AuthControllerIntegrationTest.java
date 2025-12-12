package com.scoutscouts.integration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.AuthDtos.LoginRequest;
import com.scoutscouts.web.dto.AuthDtos.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Integration tests for auth register/login flows using H2 (profile "test")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppUserRepository userRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepo.deleteAll();
    }


    // EPIC1 -> User Account Creation (KAN-9)
    @Test
    void register_thenLogin_shouldWork() throws Exception {
        // NOTE: controller is mapped at /auth (see AuthController), so use /auth/register and /auth/login
        RegisterRequest reg = new RegisterRequest("Integration User", "integ@example.com", "password12345", null, null);
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isOk());

        // Login with same credentials
        LoginRequest login = new LoginRequest("integ@example.com", "password12345");
        String loginResp = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Deserialize into a Map<String,Object> so AssertJ containsKey accepts "user"
        Map<String,Object> map = objectMapper.readValue(loginResp, new TypeReference<Map<String,Object>>() {});
        assertThat(map).containsKey("user");
    }


    // EPIC1 -> User Login (KAN-10)
    @Test
    void login_shouldFail_withWrongPassword() throws Exception {
        RegisterRequest reg = new RegisterRequest("Login Test", "login@test.com", "password123", "RENTER", null);
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)));

        LoginRequest login = new LoginRequest("login@test.com", "WRONG_PASS");
        
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().is4xxClientError()); 
    }



    // EPIC4 -> Admmin deactivate user account (KAN-15)

    @Test
    void login_ShouldFail_WhenUserIsDeactivated() throws Exception {
        AppUser bannedUser = new AppUser();
        bannedUser.setFullName("Banned User");
        bannedUser.setEmail("banned@test.com");
        bannedUser.setPasswordHash(passwordEncoder.encode("password123")); 
        bannedUser.setRole(UserRole.RENTER);
        bannedUser.setActive(false); 
        userRepo.save(bannedUser);

        com.scoutscouts.web.dto.AuthDtos.LoginRequest login = 
            new com.scoutscouts.web.dto.AuthDtos.LoginRequest("banned@test.com", "password123");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isConflict()); 
    }
}