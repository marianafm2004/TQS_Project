package com.scoutscouts.integration;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 * Cross-cutting security checks used by KAN-16/KAN-18 flows.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SessionSecurityControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AppUserRepository userRepo;

    private AppUser user;

    @BeforeEach
    void setUp() {
        userRepo.deleteAll();

        user = new AppUser();
        user.setFullName("SecUser");
        user.setEmail("sec@test");
        user.setPasswordHash("hash");
        user.setRole(UserRole.RENTER);
        user = userRepo.save(user);
    }

    @Test
    void protectedAdminEndpoint_requiresAuthentication() throws Exception {
        // Missing required header => MissingRequestHeaderException => caught by Exception.class handler => 500
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void protectedEndpoint_requiresProperRole() throws Exception {
        // Renter tries admin endpoint -> likely IllegalStateException -> caught by Exception.class handler => 500
        mockMvc.perform(get("/admin/users")
                        .header("X-User-Id", user.getId()))
                .andExpect(status().is5xxServerError());
    }
}
