package com.scoutscouts.unit;

import org.junit.jupiter.api.Test;
import com.scoutscouts.web.dto.AdminDtos.AdminUserSummary;
import java.math.BigDecimal;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;


class AdminDtoUnitTest {

    // EPIC1 -> Admin view of registered users (KAN-14)
    @Test
    void testAdminUserSummary_Creation() {
        AdminUserSummary summary = new AdminUserSummary(
            1L,
            "Admin User",
            "admin@test.com",
            "ADMIN",
            true,
            Instant.now(),
            BigDecimal.valueOf(5.0)
        );

        assertEquals(1L, summary.id());
        assertEquals("Admin User", summary.fullName());
        assertEquals("ADMIN", summary.role());
        assertTrue(summary.active());
    }

    @Test
    void testItemRentalsHistory_Creation() {
        com.scoutscouts.web.dto.AdminDtos.ItemRentalsHistory history = 
            new com.scoutscouts.web.dto.AdminDtos.ItemRentalsHistory(
                55L, 
                "Canoa", 
                "João Owner", 
                "joao@test.com", 
                BigDecimal.valueOf(4.5), 
                java.util.Collections.emptyList()
            );

        assertEquals(55L, history.itemId());
        assertEquals("Canoa", history.itemName());
        assertEquals("João Owner", history.ownerName());
        assertEquals("joao@test.com", history.ownerEmail());
    }

    @Test
    void testAdminStats_Creation() {
        com.scoutscouts.web.dto.AdminDtos.AdminStats stats = 
            new com.scoutscouts.web.dto.AdminDtos.AdminStats(
                100L, 
                20L,  
                50L,  
                200L,
                150L, 
                10L, 
                5L,   
                BigDecimal.valueOf(4.5), 
                BigDecimal.valueOf(1000.0) 
            );

        assertEquals(100L, stats.totalUsers());
        assertEquals(20L, stats.totalOwners());
        assertEquals(50L, stats.totalItems());
        assertEquals(200L, stats.totalRentals());
        assertEquals(150L, stats.completedRentals());
        assertEquals(10L, stats.activeRentals());
        assertEquals(5L, stats.disputedRentals());
        assertEquals(BigDecimal.valueOf(4.5), stats.avgRatingPlatform());
        assertEquals(BigDecimal.valueOf(1000.0), stats.totalRevenueSimulated());
    }

    @Test
    void testUserDeactivationRequest_Creation() {
        com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest req = 
            new com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest(true);

        assertTrue(req.setActive());
    }



    // EPIC4 -> Admmin deactivate user account (KAN-15)

    @Test
    void testUserDeactivationRequest_Deactivate() {
        com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest req = 
            new com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest(false);

        assertFalse(req.setActive(), "Should be false for deactivation");
    }

    @Test
    void testUserDeactivationRequest_Reactivate() {
        com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest req = 
            new com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest(true);

        assertTrue(req.setActive(), "Should be true for reactivation");
    }
}