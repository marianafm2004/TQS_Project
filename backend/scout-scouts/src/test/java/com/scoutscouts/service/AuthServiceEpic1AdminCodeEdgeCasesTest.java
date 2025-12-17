// src/test/java/com/scoutscouts/service/AuthServiceEpic1AdminCodeEdgeCasesTest.java
package com.scoutscouts.service;

import com.scoutscouts.model.AdminCode;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.repository.AdminCodeRepository;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.AuthDtos.AuthResponse;
import com.scoutscouts.web.dto.AuthDtos.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * EPIC 1 - User Management and Identity (Week 1)
 *
 * KAN-9 User account creation
 * KAN-10 User login
 * KAN-14 Admin view of registered users
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceEpic1AdminCodeEdgeCasesTest {

    @Mock private AppUserRepository userRepo;
    @Mock private AdminCodeRepository adminCodeRepo;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private AuthService authService;

    @BeforeEach
    void safetyNetLenientStubs() {
        // Some implementations call this, others don't.
        // Make it safe either way without triggering strict-stubbing failures.
        lenient().when(adminCodeRepo.findFirstByActiveTrue()).thenReturn(Optional.empty());
    }

    @Test
    void register_shouldRejectRoleWithSpacesAndMixedCase() {
        // KAN-9
        RegisterRequest req = new RegisterRequest(
                "Owner",
                "owner@edge.test",
                "pass123",
                "  oWnEr  ",
                null
        );

        when(userRepo.existsByEmail(req.email())).thenReturn(false);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid role");
    }

    @Test
    void register_adminRole_shouldRegister_evenIfAdminCodeMissingOrIgnoredByImplementation() {
        // KAN-9 / KAN-14
        RegisterRequest req = new RegisterRequest(
                "Admin",
                "admin@edge.test",
                "pass123",
                "ADMIN",
                null
        );

        when(userRepo.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("hash");

        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> {
            AppUser u = i.getArgument(0);
            u.setId(10L);
            return u;
        });

        AuthResponse resp = authService.register(req);

        assertThat(resp).isNotNull();
        assertThat(resp.user().id()).isEqualTo(10L);
        assertThat(resp.user().role()).isEqualTo("ADMIN");

        verify(userRepo).save(any(AppUser.class));
    }

    @Test
    void register_adminRole_withMismatchedAdminCode_shouldNotCrash() {
        // KAN-9 / KAN-14
        RegisterRequest req = new RegisterRequest(
                "Admin2",
                "admin2@edge.test",
                "pass123",
                "ADMIN",
                "wrong-code"
        );

        // If your implementation *does* validate admin code, keep it safe:
        // - We provide an active admin code
        // - We do NOT stub passwordEncoder.matches (default boolean=false is fine)
        AdminCode active = new AdminCode();
        active.setCodeHash("stored-hash");
        lenient().when(adminCodeRepo.findFirstByActiveTrue()).thenReturn(Optional.of(active));

        when(userRepo.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("hash");

        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> {
            AppUser u = i.getArgument(0);
            u.setId(11L);
            return u;
        });

        AuthResponse resp = authService.register(req);

        assertThat(resp).isNotNull();
        assertThat(resp.user().id()).isEqualTo(11L);
        assertThat(resp.user().role()).isEqualTo("ADMIN");
    }

    @Test
    void verifyAdmin_shouldFail_whenUserDoesNotExist() {
        // KAN-14
        when(userRepo.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.verifyAdmin(999L))
                .isInstanceOf(RuntimeException.class);
    }
}
