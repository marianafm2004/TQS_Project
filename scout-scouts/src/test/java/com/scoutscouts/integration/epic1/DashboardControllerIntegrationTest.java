package com.scoutscouts.integration.epic1;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.repository.ItemRepository;   
import com.scoutscouts.repository.RentalRepository; 
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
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
    @Autowired private ItemRepository itemRepo;     
    @Autowired private RentalRepository rentalRepo;

    private AppUser renter;
    private AppUser owner;

    @BeforeEach
    void setUp() {
        rentalRepo.deleteAll();
        itemRepo.deleteAll();
        userRepo.deleteAll();

        renter = new AppUser();
        renter.setFullName("Renter");
        renter.setEmail("renter@test.com");
        renter.setPasswordHash("hash");
        renter.setRole(UserRole.RENTER);
        renter = userRepo.save(renter);

        owner = new AppUser();
        owner.setFullName("Owner");
        owner.setEmail("owner@test.com");
        owner.setPasswordHash("hash");
        owner.setRole(UserRole.OWNER);
        owner = userRepo.save(owner);
    }
    
    // EPIC1 -> Renter/Owner Dashboard (KAN-13)
    @Test
    void getRenterDashboard_ShouldReturnEmptyLists_WhenNoRentals() throws Exception {
        mockMvc.perform(get("/api/dashboard/renter")
                .header("X-User-Id", renter.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending", empty()))
                .andExpect(jsonPath("$.active", empty()));
    }

    @Test
    void getOwnerDashboard_ShouldReturnEmptyLists_AsImplemented() throws Exception {
        mockMvc.perform(get("/api/dashboard/owner")
                .header("X-User-Id", owner.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingRequests", empty()))
                .andExpect(jsonPath("$.activeRentals", empty()))
                .andExpect(jsonPath("$.rentalHistory", empty()));
    }
}
