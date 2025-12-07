package com.scoutscouts.unit;

import com.scoutscouts.model.AdminCode;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AdminCodeRepository;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.web.dto.AuthDtos.AuthResponse;
import com.scoutscouts.web.dto.AuthDtos.LoginRequest;
import com.scoutscouts.web.dto.AuthDtos.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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

    // ---------- Register tests ----------

    @Test
    void register_defaultsToRenter_whenRoleNull() {
        RegisterRequest req = mock(RegisterRequest.class);
        when(req.fullName()).thenReturn("Teste");
        when(req.email()).thenReturn("teste@example.com");
        when(req.password()).thenReturn("senha123");
        when(req.role()).thenReturn(null);
        when(req.adminCode()).thenReturn(null);

        when(userRepo.existsByEmail("teste@example.com")).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("hashed");

        when(userRepo.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser u = invocation.getArgument(0);
            u.setId(100L);
            return u;
        });

        AuthResponse resp = authService.register(req);

        assertThat(resp).isNotNull();
        assertThat(resp.user().email()).isEqualTo("teste@example.com");
        assertThat(resp.user().role()).isEqualTo(UserRole.RENTER.name());
        verify(userRepo).save(any(AppUser.class));
    }

    @Test
    void register_shouldThrow_whenInvalidRole() {
        RegisterRequest req = mock(RegisterRequest.class);
        when(req.fullName()).thenReturn("Teste");
        when(req.email()).thenReturn("x@example.com");
        when(req.password()).thenReturn("senha123");
        when(req.role()).thenReturn("invalid-role");
        when(req.adminCode()).thenReturn(null);

        when(userRepo.existsByEmail("x@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid role");
        verify(userRepo, never()).save(any());
    }

    @Test
    void register_shouldThrow_whenAdminCodeMissing() {
        RegisterRequest req = mock(RegisterRequest.class);
        when(req.fullName()).thenReturn("Admin Test");
        when(req.email()).thenReturn("admin@example.com");
        when(req.password()).thenReturn("senha123");
        when(req.role()).thenReturn("admin");
        when(req.adminCode()).thenReturn(null);

        AdminCode code = new AdminCode();
        code.setCodeHash("somehash");
        when(adminCodeRepo.findFirstByActiveTrue()).thenReturn(Optional.of(code));
        when(userRepo.existsByEmail("admin@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Admin code required");
        verify(userRepo, never()).save(any());
    }

    @Test
    void register_shouldThrow_whenAdminCodeInvalid() {
        RegisterRequest req = mock(RegisterRequest.class);
        when(req.fullName()).thenReturn("Admin Test");
        when(req.email()).thenReturn("admin2@example.com");
        when(req.password()).thenReturn("senha123");
        when(req.role()).thenReturn("admin");
        when(req.adminCode()).thenReturn("wrong-code");

        AdminCode code = new AdminCode();
        code.setCodeHash("stored-hash");
        when(adminCodeRepo.findFirstByActiveTrue()).thenReturn(Optional.of(code));
        when(passwordEncoder.matches("wrong-code", "stored-hash")).thenReturn(false);
        when(userRepo.existsByEmail("admin2@example.com")).thenReturn(false);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid admin code");
        verify(userRepo, never()).save(any());
    }

    @Test
    void register_shouldCreateAdmin_whenAdminCodeValid() {
        RegisterRequest req = mock(RegisterRequest.class);
        when(req.fullName()).thenReturn("Admin OK");
        when(req.email()).thenReturn("adminok@example.com");
        when(req.password()).thenReturn("senha123");
        when(req.role()).thenReturn("admin");
        when(req.adminCode()).thenReturn("correct-code");

        AdminCode code = new AdminCode();
        code.setCodeHash("stored-hash");
        when(adminCodeRepo.findFirstByActiveTrue()).thenReturn(Optional.of(code));
        when(passwordEncoder.matches("correct-code", "stored-hash")).thenReturn(true);
        when(passwordEncoder.encode("senha123")).thenReturn("hashed-pass");
        when(userRepo.existsByEmail("adminok@example.com")).thenReturn(false);

        when(userRepo.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser u = invocation.getArgument(0);
            u.setId(200L);
            return u;
        });

        AuthResponse resp = authService.register(req);

        assertThat(resp).isNotNull();
        assertThat(resp.user().role()).isEqualTo(UserRole.ADMIN.name());
        verify(userRepo).save(any(AppUser.class));
    }

    // ---------- Login tests ----------

    @Test
    void login_shouldThrow_whenEmailNotFound() {
        LoginRequest req = mock(LoginRequest.class);
        when(req.email()).thenReturn("missing@example.com");

        when(userRepo.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid email or password");
    }

    @Test
    void login_shouldThrow_whenPasswordInvalid() {
        LoginRequest req = mock(LoginRequest.class);
        when(req.email()).thenReturn("user@example.com");
        when(req.password()).thenReturn("badpass");

        AppUser dbUser = new AppUser();
        dbUser.setEmail("user@example.com");
        dbUser.setPasswordHash("stored-hash");
        dbUser.setActive(true);
        dbUser.setRole(UserRole.RENTER);

        when(userRepo.findByEmail("user@example.com")).thenReturn(Optional.of(dbUser));
        when(passwordEncoder.matches("badpass", "stored-hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid email or password");
    }

    @Test
    void login_shouldReturnAuthResponse_whenCredentialsValid() {
        LoginRequest req = mock(LoginRequest.class);
        when(req.email()).thenReturn("ok@example.com");
        when(req.password()).thenReturn("rightpass");

        AppUser dbUser = new AppUser();
        dbUser.setId(7L);
        dbUser.setFullName("Ok User");
        dbUser.setEmail("ok@example.com");
        dbUser.setPasswordHash("stored-hash");
        dbUser.setActive(true);
        dbUser.setRole(UserRole.RENTER);

        when(userRepo.findByEmail("ok@example.com")).thenReturn(Optional.of(dbUser));
        when(passwordEncoder.matches("rightpass", "stored-hash")).thenReturn(true);

        AuthResponse resp = authService.login(req);

        assertThat(resp).isNotNull();
        assertThat(resp.user().email()).isEqualTo("ok@example.com");
        assertThat(resp.user().id()).isEqualTo(7L);
    }

    // ---------- Role case-insensitive test ----------

    @Test
    void register_shouldTreatRoleCaseInsensitive() {
        RegisterRequest req = mock(RegisterRequest.class);
        when(req.fullName()).thenReturn("Case Test");
        when(req.email()).thenReturn("case@example.com");
        when(req.password()).thenReturn("pw");
        when(req.role()).thenReturn("Owner"); // mixed case
        when(req.adminCode()).thenReturn(null);

        when(userRepo.existsByEmail("case@example.com")).thenReturn(false);
        when(passwordEncoder.encode("pw")).thenReturn("h");

        when(userRepo.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser u = invocation.getArgument(0);
            u.setId(55L);
            return u;
        });

        AuthResponse resp = authService.register(req);

        assertThat(resp).isNotNull();
        assertThat(resp.user().role()).isEqualTo(UserRole.OWNER.name());
        verify(userRepo).save(any(AppUser.class));
    }
}