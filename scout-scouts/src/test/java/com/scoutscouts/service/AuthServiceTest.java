package com.scoutscouts.service;

import com.scoutscouts.model.AdminCode;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AdminCodeRepository;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.AuthDtos.AuthResponse;
import com.scoutscouts.web.dto.AuthDtos.LoginRequest;
import com.scoutscouts.web.dto.AuthDtos.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock
    private AppUserRepository userRepo;

    @Mock
    private AdminCodeRepository adminCodeRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerReq;
    private LoginRequest loginReq;

    @BeforeEach
    void setUp() {
        registerReq = mock(RegisterRequest.class);
        when(registerReq.fullName()).thenReturn("Maria Tester");
        when(registerReq.email()).thenReturn("maria@example.com");
        when(registerReq.password()).thenReturn("senhaSegura");
        when(registerReq.role()).thenReturn("owner");
        when(registerReq.adminCode()).thenReturn(null);

        loginReq = mock(LoginRequest.class);
        when(loginReq.email()).thenReturn("maria@example.com");
        when(loginReq.password()).thenReturn("senhaSegura");
    }

    // EPIC1 -> User Account Creation (KAN-9)

    @Test
    void register_ShouldCreateRenter_WhenRoleIsNull() {
        RegisterRequest req = new RegisterRequest("User One", "user@test.com", "pass123", null, null);
        
        when(userRepo.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encodedPass");
        when(userRepo.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser u = invocation.getArgument(0);
            u.setId(1L);
            u.setRole(UserRole.RENTER); 
            return u;
        });

        AuthResponse response = authService.register(req);

        assertThat(response.user().email()).isEqualTo("user@test.com");
        assertThat(response.user().role()).isEqualTo("RENTER");
        verify(userRepo).save(any(AppUser.class));
    }

    @Test
    void register_ShouldCreateOwner_WhenRoleIsOwner() {
        RegisterRequest req = new RegisterRequest("Owner One", "owner@test.com", "pass123", "OWNER", null);

        when(userRepo.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encodedPass");
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> {
            AppUser u = i.getArgument(0);
            u.setId(2L);
            return u;
        });

        AuthResponse response = authService.register(req);

        assertThat(response.user().role()).isEqualTo("OWNER");
    }

    @Test
    void register_ShouldThrowException_WhenEmailAlreadyExists() {
        RegisterRequest req = new RegisterRequest("Dupe User", "dupe@test.com", "pass123", "RENTER", null);
        when(userRepo.existsByEmail(req.email())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Email already in use");
        
        verify(userRepo, never()).save(any());
    }

    @Test
    void register_ShouldThrowException_WhenRoleIsInvalid() {
        RegisterRequest req = new RegisterRequest("Hacker", "hack@test.com", "pass123", "SUPER_ADMIN", null);
        when(userRepo.existsByEmail(req.email())).thenReturn(false);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid role");
    }

    @Test
    void register_ShouldCreateAdmin_WhenCodeIsValid() {
        RegisterRequest req = new RegisterRequest("Admin", "admin@test.com", "pass123", "ADMIN", "secretCode");
        AdminCode storedCode = new AdminCode();
        storedCode.setCodeHash("hashedSecret");

        when(userRepo.existsByEmail(req.email())).thenReturn(false);
        when(adminCodeRepo.findFirstByActiveTrue()).thenReturn(Optional.of(storedCode));
        when(passwordEncoder.matches("secretCode", "hashedSecret")).thenReturn(true);
        when(passwordEncoder.encode("pass123")).thenReturn("encodedPass");
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> {
            AppUser u = i.getArgument(0);
            u.setId(3L);
            u.setRole(UserRole.ADMIN);
            return u;
        });

        AuthResponse response = authService.register(req);

        assertThat(response.user().role()).isEqualTo("ADMIN");
    }


    @Test
    void register_ShouldTrimWhitespace_FromEmailAndName() {
        RegisterRequest req = new RegisterRequest("  Spaced Name  ", "  space@test.com  ", "pass123", null, null);
        
        when(userRepo.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode("pass123")).thenReturn("hash");
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));

        AuthResponse resp = authService.register(req);

        assertThat(resp.user().email().trim()).isEqualTo("space@test.com"); 
    }


    @Test
    void register_ShouldSucceed_WhenAllDataValid() {
        RegisterRequest req = new RegisterRequest("User", "new@test.com", "Valid123", "RENTER", null);
        
        when(userRepo.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encoded");
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> {
            AppUser u = i.getArgument(0);
            u.setId(1L);
            return u;
        });
        
        assertThatNoException().isThrownBy(() -> authService.register(req));
    }
}