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

import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class DashboardControllerIntegrationTest {
    
    @Autowired private MockMvc mockMvc;
    @Autowired private AppUserRepository userRepo;

    private AppUser renter;

    @BeforeEach
    void setUp() {
        renter = new AppUser();
        renter.setFullName("Renter");
        renter.setEmail("renter@test.com");
        renter.setPasswordHash("hash");
        renter.setRole(UserRole.RENTER);
        renter = userRepo.save(renter);
    }
    
    // EPIC1 -> User Login (KAN-10)
    @Test
    void getRenterDashboard_ShouldReturnEmptyLists_WhenNoRentals() throws Exception {
        mockMvc.perform(get("/api/dashboard/renter")
                .header("X-User-Id", renter.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending", empty()))
                .andExpect(jsonPath("$.active", empty()));
    }
}
