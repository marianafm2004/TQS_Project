package com.scoutscouts.unit.epic1;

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
}