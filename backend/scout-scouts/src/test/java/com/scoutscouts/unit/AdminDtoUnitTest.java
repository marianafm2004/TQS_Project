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
                10, 2, 5, 20, 5, 1, 0, 
                BigDecimal.valueOf(4.0), 
                BigDecimal.valueOf(100.0)
            );

        assertEquals(10, stats.totalUsers());
        assertEquals(BigDecimal.valueOf(100.0), stats.totalRevenueSimulated());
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