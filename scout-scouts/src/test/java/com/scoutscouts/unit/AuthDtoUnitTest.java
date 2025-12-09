package com.scoutscouts.unit;

import org.junit.jupiter.api.Test;

import com.scoutscouts.web.dto.AuthDtos.RegisterRequest;

import static org.junit.jupiter.api.Assertions.*;

public class AuthDtoUnitTest {
    
    // EPIC1 -> User Account Creation (KAN-9)
    @Test
    void testRegisterRequest_Creation() {
        RegisterRequest req = new RegisterRequest(
            "Nome", 
            "email@test.com", 
            "pass123", 
            "OWNER", 
            "code"
        );

        assertEquals("Nome", req.fullName());
        assertEquals("email@test.com", req.email());
        assertEquals("OWNER", req.role());
    }
}
