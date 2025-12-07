package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AdminCodeRepository;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.AuthDtos.AuthResponse;
import com.scoutscouts.web.dto.AuthDtos.AuthUser;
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

    @Test
    void register_shouldCreateUser_whenDataValid() {
        when(userRepo.existsByEmail("maria@example.com")).thenReturn(false);
        when(passwordEncoder.encode("senhaSegura")).thenReturn("hashed-pass");

        when(userRepo.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser u = invocation.getArgument(0);
            u.setId(10L);
            return u;
        });

        AuthResponse resp = authService.register(registerReq);

        assertThat(resp).isNotNull();
        AuthUser u = resp.user();
        assertThat(u).isNotNull();
        assertThat(u.email()).isEqualTo("maria@example.com");
        assertThat(u.role()).isEqualTo(UserRole.OWNER.name());
        verify(userRepo).save(any(AppUser.class));
    }

    @Test
    void register_shouldThrow_whenEmailExists() {
        when(userRepo.existsByEmail("maria@example.com")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(registerReq))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Email already in use");
        verify(userRepo, never()).save(any());
    }

    @Test
    void login_shouldReturnAuthResponse_whenCredentialsValid() {
        AppUser dbUser = new AppUser();
        dbUser.setId(5L);
        dbUser.setEmail("maria@example.com");
        dbUser.setPasswordHash("hashed-pass");
        dbUser.setActive(true);
        dbUser.setFullName("Maria Tester");
        dbUser.setRole(UserRole.RENTER);

        when(userRepo.findByEmail("maria@example.com")).thenReturn(Optional.of(dbUser));
        when(passwordEncoder.matches("senhaSegura", "hashed-pass")).thenReturn(true);

        AuthResponse resp = authService.login(loginReq);

        assertThat(resp).isNotNull();
        assertThat(resp.user().email()).isEqualTo("maria@example.com");
    }

    @Test
    void login_shouldThrow_whenAccountDeactivated() {
        AppUser dbUser = new AppUser();
        dbUser.setId(5L);
        dbUser.setEmail("maria@example.com");
        dbUser.setPasswordHash("hashed-pass");
        dbUser.setActive(false); // deactivated

        when(userRepo.findByEmail("maria@example.com")).thenReturn(Optional.of(dbUser));
        when(passwordEncoder.matches("senhaSegura", "hashed-pass")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(loginReq))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("deactivated");
    }
}