package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthValidationControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppUserRepository userRepo;

    @BeforeEach
    void setUp() {
        userRepo.deleteAll();
    }


    // EPIC1 -> User Account Creation (KAN-9)
    
    @Test
    void register_shouldRejectInvalidEmail() throws Exception {
        RegisterRequest reg = new RegisterRequest("Invalid Email", "not-an-email", "strongPass1", null, null);
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void register_shouldRejectShortPassword() throws Exception {
        RegisterRequest reg = new RegisterRequest("Short PW", "shortpw@example.com", "123", null, null);
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void register_shouldRejectDuplicateEmail() throws Exception {
        // create existing user
        AppUser existing = new AppUser();
        existing.setFullName("Exists");
        existing.setEmail("exists@example.com");
        existing.setPasswordHash("hash");
        existing.setRole(UserRole.RENTER);
        userRepo.save(existing);

        RegisterRequest reg = new RegisterRequest("Duplicate", "exists@example.com", "strongPass1", null, null);
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().is4xxClientError());
    }
}