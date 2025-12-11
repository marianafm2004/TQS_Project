package com.scoutscouts.unit.epic1;

import org.junit.jupiter.api.Test;

import com.scoutscouts.service.AdminService.AdminUpdateUserRequest;
import com.scoutscouts.service.AdminService.PlatformStats;
import com.scoutscouts.service.AdminService.UserResponse;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AdminDtoUnitTest {

    // EPIC1 -> Admin view of registered users (KAN-14)
    
    @Test
    void testUserResponse_Creation() {
        UserResponse response = new UserResponse(
            1L,
            "Admin User",
            "admin@test.com",
            "ADMIN",
            "912345678",
            "Lisboa",
            LocalDate.now(),
            true,  
            true, 
            Instant.now()
        );

        assertEquals(1L, response.id());
        assertEquals("Admin User", response.fullName());
        assertEquals("ADMIN", response.role());
        assertTrue(response.active());
    }

    @Test
    void testPlatformStats_Creation() {
        PlatformStats stats = new PlatformStats(
            10,
            5,  
            5, 
            20,
            50, 
            2   
        );

        assertEquals(10, stats.totalUsers());
        assertEquals(5, stats.totalOwners());
    }

    @Test
    void testAdminUpdateUserRequest_Creation() {
        AdminUpdateUserRequest req = new AdminUpdateUserRequest(
            null,  
            null, 
            false  
        );

        assertFalse(req.active());
    }
}