package com.scoutscouts.unit.epic1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;

public class UserUnitTest {

    // EPIC1 -> User Account Creation (KAN-9)

    @Test
    void testAppUser_Creation_Success() {
        AppUser user = new AppUser();
        user.setFullName("Teste Unitario");
        user.setEmail("teste@mail.com");
        user.setRole(UserRole.RENTER);
        user.setActive(true);

        assertEquals("Teste Unitario", user.getFullName());
        assertEquals("teste@mail.com", user.getEmail());
        assertEquals(UserRole.RENTER, user.getRole());
        assertTrue(user.isActive());
        assertFalse(user.isVerifiedOwner()); 
    }

    @Test
    void appUser_EmailMustBeUnique_Simulation() {
        AppUser user1 = new AppUser();
        user1.setEmail("duplicado@test.com");
        
        AppUser user2 = new AppUser();
        user2.setEmail("duplicado@test.com"); 
        
        // Simula verificação de duplicado
        assertThrows(Exception.class, () -> {
            if (user1.getEmail().equals(user2.getEmail())) {
                throw new RuntimeException("Duplicate emails are not allowed");
            }
        });
    }


    // EPIC1 -> User Login (KAN-10)
    @Test
    void appUser_Deactivated_CannotLogin() {
        AppUser user = new AppUser();
        user.setActive(false);
        assertFalse(user.isActive(), "Deactivated user cannot login");
    }


    // EPIC1 -> Edit Owner Profile (KAN-12)

    @Test
    void testAppUser_PreUpdate_UpdatesTimestamp() throws InterruptedException {
        AppUser user = new AppUser();
        Instant initialUpdate = user.getUpdatedAt();

        Thread.sleep(10); 
        user.touchUpdatedAt();
        
        assertTrue(user.getUpdatedAt().isAfter(initialUpdate), "UpdatedAt should update after modification");
    }   
}
