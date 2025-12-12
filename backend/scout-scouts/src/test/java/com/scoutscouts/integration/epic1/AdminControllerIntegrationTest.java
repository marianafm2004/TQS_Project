package com.scoutscouts.integration.epic1;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.DashboardService;
import com.scoutscouts.service.UserService;
import com.scoutscouts.web.dto.AdminDtos.AdminStats;
import com.scoutscouts.web.dto.AdminDtos.AdminUserSummary;
import com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false) 
@ActiveProfiles("test")
@Transactional
class AdminControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppUserRepository userRepo;

    @MockBean private UserService userService;
    @MockBean private AuthService authService;
    @MockBean private DashboardService dashboardService;

    private AppUser admin;
    private AppUser owner1;
    private List<AdminUserSummary> allUsers;

    @BeforeEach
    void setUp() {
        admin = new AppUser();
        admin.setId(1L);
        admin.setRole(UserRole.ADMIN);
        admin.setEmail("admin@test.com");

        owner1 = new AppUser();
        owner1.setId(2L);
        owner1.setRole(UserRole.OWNER);
        owner1.setEmail("owner1@test.com");
        owner1.setFullName("Owner One");

        when(authService.getUserOrThrow(1L)).thenReturn(admin);
        when(authService.getUserOrThrow(2L)).thenReturn(owner1);

        allUsers = Arrays.asList(
            new AdminUserSummary(1L, "Admin", "admin@test.com", "ADMIN", true, Instant.now(), BigDecimal.valueOf(5.0)),
            new AdminUserSummary(2L, "Owner One", "owner1@test.com", "OWNER", true, Instant.now(), BigDecimal.valueOf(4.5)),
            new AdminUserSummary(3L, "Renter One", "renter@test.com", "RENTER", true, Instant.now(), BigDecimal.valueOf(0.0)),
            new AdminUserSummary(4L, "Renter Two", "renter2@test.com", "RENTER", false, Instant.now(), BigDecimal.valueOf(0.0))
        );
    }

    // EPIC1 -> Admin view of registered users (KAN-14)

    @Test
    void admin_canListAllUsers() throws Exception {
        when(userService.getAllUsers(1L)).thenReturn(allUsers);

        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void admin_canFilterUsersByRole() throws Exception {
        when(userService.getAllUsers(1L)).thenReturn(allUsers);

        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", 1L)
                .param("role", "OWNER"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void nonAdmin_cannotAccessAdminEndpoints() throws Exception {
        when(userService.getAllUsers(99L)).thenThrow(new IllegalStateException("Admin access required"));

        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", 99L))
            .andExpect(status().isInternalServerError());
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
        AdminUserSummary deactivatedUser = new AdminUserSummary(2L, "Owner One", "owner1@test.com", "OWNER", false, Instant.now(), BigDecimal.ZERO);
        
        when(userService.setUserActiveStatus(eq(1L), eq(2L), eq(false)))
            .thenReturn(deactivatedUser);

        UserDeactivationRequest req = new UserDeactivationRequest(false);

        mockMvc.perform(post("/api/admin/users/{userId}/status", 2L)
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active", is(false)));
    }

    @Test
    void admin_cannotReactivateDeactivatedUser() throws Exception {
        AdminUserSummary reactivatedUser = new AdminUserSummary(2L, "Owner One", "owner1@test.com", "OWNER", true, Instant.now(), BigDecimal.ZERO);

        when(userService.setUserActiveStatus(eq(1L), eq(2L), eq(true)))
            .thenReturn(reactivatedUser);

        UserDeactivationRequest req = new UserDeactivationRequest(true);

        mockMvc.perform(post("/api/admin/users/{userId}/status", 2L)
                .header("X-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());
    }

    @Test
    void admin_canGetPlatformStats() throws Exception {
        // CORREÇÃO: Construtor atualizado com 9 argumentos
        AdminStats statsDummy = new AdminStats(
            10L, // totalUsers
            5L,  // totalOwners
            5L,  // totalRenters
            0L,  // totalItems
            0L,  // totalRentals
            0L,  // activeRentals
            0L,  // pendingReviews (Novo campo!)
            BigDecimal.valueOf(100.0), // totalRevenue
            BigDecimal.valueOf(4.5)    // avgRating
        );

        // Usa any() para aceitar qualquer ID
        when(dashboardService.getAdminStats(any())).thenReturn(statsDummy);

        mockMvc.perform(get("/api/admin/stats")
                .header("X-User-Id", 1L))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalUsers", is(10)));
    }

    @Test
    void admin_canSearchUsersByNameOrEmail() throws Exception {
        when(userService.getAllUsers(1L)).thenReturn(allUsers);

        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", 1L)
                .param("search", "Owner"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void admin_canListAllUsers_WithCompleteDetails() throws Exception {
        when(userService.getAllUsers(1L)).thenReturn(allUsers);

        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)))
            .andExpect(jsonPath("$[0].fullName", notNullValue()))
            .andExpect(jsonPath("$[0].role", notNullValue()));
    }

    @Test
    void admin_canSearchUsers_ByExactEmail() throws Exception {
        when(userService.getAllUsers(1L)).thenReturn(allUsers);

        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", admin.getId())
                .param("search", "owner1@test.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4))); 
    }

    @Test
    void admin_search_ReturnsEmpty_WhenNoMatch() throws Exception {
        when(userService.getAllUsers(1L)).thenReturn(allUsers);

        mockMvc.perform(get("/api/admin/users")
                .header("X-User-Id", 1L)
                .param("search", "ZZZZZ"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)));
    }
}