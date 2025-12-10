package com.scoutscouts.unit.epic1;

import org.junit.jupiter.api.Test;

import com.scoutscouts.web.dto.AuthDtos.LoginRequest;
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

    // EPIC1 -> User Login (KAN-10)
    @Test
    void testLoginRequest_Creation() {
        LoginRequest req = new LoginRequest("login@test.com", "senha");

        assertEquals("login@test.com", req.email());
        assertEquals("senha", req.password());
    }
}
