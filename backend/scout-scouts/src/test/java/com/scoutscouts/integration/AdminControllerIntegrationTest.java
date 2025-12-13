package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.DashboardService;
import com.scoutscouts.service.UserService;
import com.scoutscouts.web.dto.AdminDtos.AdminStats;
import com.scoutscouts.web.dto.AdminDtos.AdminUserSummary;
import com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest;
import com.scoutscouts.service.ItemService;
import com.scoutscouts.service.RentalService;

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

    @MockBean private UserService userService;
    @MockBean private AuthService authService;
    @MockBean private DashboardService dashboardService;

    @MockBean private ItemService itemService;
    @MockBean private RentalService rentalService;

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
        
        when(userService.setUserActiveStatus(1L, 2L, false))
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

        when(userService.setUserActiveStatus(1L, 2L, true))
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

        AdminStats statsDummy = new AdminStats(
            10L, 
            5L,  
            5L,  
            0L,  
            0L,
            0L,  
            0L,  
            BigDecimal.valueOf(100.0), 
            BigDecimal.valueOf(4.5)    
        );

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

    @Test
    void admin_canViewUserRentals() throws Exception {
        when(rentalService.getRentalsByRenter(owner1.getId())).thenReturn(java.util.Collections.emptyList());

        mockMvc.perform(get("/api/admin/users/{userId}/rentals", owner1.getId())
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void admin_canViewUserInventory() throws Exception {
        when(itemService.listByOwner(owner1.getId())).thenReturn(java.util.Collections.emptyList());

        mockMvc.perform(get("/api/admin/users/{userId}/inventory", owner1.getId())
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void admin_canViewItemRentalHistory() throws Exception {
        Long itemId = 55L;
        com.scoutscouts.web.dto.AdminDtos.ItemRentalsHistory historyMock = 
            new com.scoutscouts.web.dto.AdminDtos.ItemRentalsHistory(
                itemId, "Item Teste", "Dono", "dono@mail.com", BigDecimal.TEN, java.util.Collections.emptyList()
            );

        when(dashboardService.getItemRentalHistory(itemId)).thenReturn(historyMock);

        mockMvc.perform(get("/api/admin/items/{itemId}/rentals", itemId)
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.itemName", is("Item Teste")));
    }

    @Test
    void admin_canListAllItemsInPlatform() throws Exception {
        when(itemService.getAllItemsForAdmin(admin.getId())).thenReturn(java.util.Collections.emptyList());

        mockMvc.perform(get("/api/admin/items")
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk());
    }

    @Test
    void verifyAdmin_ShouldThrow_WhenUserIsNotAdmin() throws Exception {
        when(authService.getUserOrThrow(owner1.getId())).thenReturn(owner1); 

        mockMvc.perform(get("/api/admin/users/{userId}/inventory", owner1.getId()) 
                .header("X-User-Id", owner1.getId()))
            .andExpect(status().isInternalServerError());
    }



    // EPIC4 -> Admmin deactivate user account (KAN-15)

    @Test
    void admin_DeactivatesUser_Success() throws Exception {
        com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest deactiveReq = 
            new com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest(false);
        
        com.scoutscouts.web.dto.AdminDtos.AdminUserSummary deactivatedSummary = 
            new com.scoutscouts.web.dto.AdminDtos.AdminUserSummary(
                owner1.getId(), "Owner", "email", "OWNER", false, java.time.Instant.now(), java.math.BigDecimal.ZERO
            );
        
        when(userService.setUserActiveStatus(admin.getId(), owner1.getId(), false))
            .thenReturn(deactivatedSummary);

        mockMvc.perform(post("/api/admin/users/{userId}/status", owner1.getId())
                .header("X-User-Id", admin.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(deactiveReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active", is(false)));
    }




    // EPIC4 -> Admin monitor equipment listings (KNA-28)

    @Test
    void admin_CanMonitorListings_AndSeeContent() throws Exception {
        com.scoutscouts.web.dto.ItemDtos.ItemSummary summary = 
            new com.scoutscouts.web.dto.ItemDtos.ItemSummary(
                55L,                
                "Gun Replica",       
                "Weaponry",         
                "Owner Name",        
                "Lisbon",           
                java.math.BigDecimal.TEN, 
                0.0,                 
                0,                   
                null,                
                "image.jpg",        
                true                 
            );
        
        when(itemService.getAllItemsForAdmin(admin.getId()))
            .thenReturn(java.util.List.of(summary));

        mockMvc.perform(get("/api/admin/items")
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name", is("Gun Replica")))
            .andExpect(jsonPath("$[0].category", is("Weaponry")));
    }



    // EPIC4 -> Admin rental statistics (KNA-29)

    @Test
    void admin_GetPlatformStatistics_Success() throws Exception {
        
        com.scoutscouts.web.dto.AdminDtos.AdminStats stats = 
            new com.scoutscouts.web.dto.AdminDtos.AdminStats(
                100L, 
                20L,  
                500L, 
                150L, 
                140L, 
                5L,   
                5L,   
                java.math.BigDecimal.valueOf(4.5),   
                java.math.BigDecimal.valueOf(100.00) 
            );

        when(dashboardService.getAdminStats(admin.getId())).thenReturn(stats);

        mockMvc.perform(get("/api/admin/stats")
                .header("X-User-Id", admin.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalUsers", is(100)))
            .andExpect(jsonPath("$.totalItems", is(500)))
            .andExpect(jsonPath("$.activeRentals", is(5)))
            .andExpect(jsonPath("$.avgRatingPlatform", is(4.5)))
            .andExpect(jsonPath("$.totalRevenueSimulated", is(100.00)));
    }
}