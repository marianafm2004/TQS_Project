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
        // Attempt to call admin endpoint without X-User-Id header
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void protectedEndpoint_requiresProperRole() throws Exception {
        // Renter tries to call admin endpoint
        mockMvc.perform(get("/admin/users")
                .header("X-User-Id", user.getId()))
                .andExpect(status().is4xxClientError());
    }
}