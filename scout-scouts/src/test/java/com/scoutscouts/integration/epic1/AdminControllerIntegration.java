package com.scoutscouts.integration.epic1;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AppUserRepository userRepo;

    private AppUser admin;
    private AppUser owner1;
    private AppUser owner2;
    private AppUser renter;

    @BeforeEach
    void setUp() {
        userRepo.deleteAll();

        admin = new AppUser();
        admin.setFullName("Admin User");
        admin.setEmail("admin@test.com");
        admin.setPasswordHash("hash");
        admin.setRole(UserRole.ADMIN);
        admin.setActive(true);
        admin = userRepo.save(admin);

        owner1 = new AppUser();
        owner1.setFullName("Owner One");
        owner1.setEmail("owner1@test.com");
        owner1.setPasswordHash("hash");
        owner1.setRole(UserRole.OWNER);
        owner1.setActive(true);
        owner1 = userRepo.save(owner1);

        owner2 = new AppUser();
        owner2.setFullName("Owner Two");
        owner2.setEmail("owner2@test.com");
        owner2.setPasswordHash("hash");
        owner2.setRole(UserRole.OWNER);
        owner2.setActive(true);
        owner2 = userRepo.save(owner2);

        renter = new AppUser();
        renter.setFullName("Renter User");
        renter.setEmail("renter@test.com");
        renter.setPasswordHash("hash");
        renter.setRole(UserRole.RENTER);
        renter.setActive(true);
        renter = userRepo.save(renter);
    }

    // EPIC1 -> Admin view of registered users (KAN-14)

    @Test
    void admin_canListAllUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)))
            .andExpect(jsonPath("$[*].email", containsInAnyOrder(
                    admin.getEmail(),
                    owner1.getEmail(),
                    owner2.getEmail(),
                    renter.getEmail()
            )));
    }

    @Test
    void admin_canFilterUsersByRole() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", admin.getId())
                .param("role", "OWNER"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].role", everyItem(is("OWNER"))));
    }

    @Test
    void nonAdmin_cannotAccessAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", renter.getId()))
            .andExpect(status().is5xxServerError());
    }

    @Test
    void admin_canGetSingleUser() throws Exception {
        mockMvc.perform(get("/api/admin/users/{userId}", owner1.getId())
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(owner1.getId().intValue())))
            .andExpect(jsonPath("$.email", is(owner1.getEmail())))
            .andExpect(jsonPath("$.role", is("OWNER")));
    }

    @Test
    void admin_canDeactivateUser() throws Exception {
        mockMvc.perform(put("/api/admin/users/{userId}", owner1.getId())
                .header("X-User-Id", admin.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active", is(false)));

        AppUser updated = userRepo.findById(owner1.getId()).orElseThrow();
        assertThat(updated.isActive()).isFalse();
    }

    @Test
    void admin_cannotReactivateDeactivatedUser() throws Exception {
        owner1.setActive(false);
        userRepo.save(owner1);

        mockMvc.perform(put("/api/admin/users/{userId}", owner1.getId())
                .header("X-User-Id", admin.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": true}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error",
                    containsString("Cannot reactivate user. Users can only be deactivated.")));

        AppUser updated = userRepo.findById(owner1.getId()).orElseThrow();
        assertThat(updated.isActive()).isFalse();
    }

    @Test
    void admin_canGetPlatformStats() throws Exception {
        mockMvc.perform(get("/api/admin/stats")
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalUsers", is(4)))
            .andExpect(jsonPath("$.totalOwners", is(2)))
            .andExpect(jsonPath("$.totalRenters", is(1)))
            .andExpect(jsonPath("$.totalItems", is(0)))
            .andExpect(jsonPath("$.totalRentals", is(0)))
            .andExpect(jsonPath("$.activeRentals", is(0)));
    }

    @Test
    void admin_canSearchUsersByNameOrEmail() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", admin.getId())
                .param("search", "Renter"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].email", is("renter@test.com")));
    }

    @Test
    void admin_canListAllUsers_WithCompleteDetails() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)))

            .andExpect(jsonPath("$[0].fullName", notNullValue()))
            .andExpect(jsonPath("$[0].role", notNullValue()));
    }

    @Test
    void admin_canSearchUsers_ByExactEmail() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", admin.getId())
                .param("search", "owner1@test.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].fullName", is("Owner One")));
    }

    @Test
    void admin_search_ReturnsEmpty_WhenNoMatch() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", admin.getId())
                .param("search", "NaoExisteNinguemComEsteNome"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }
}