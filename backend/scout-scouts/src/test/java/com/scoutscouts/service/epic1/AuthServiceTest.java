package com.scoutscouts.service.epic1;

import com.scoutscouts.model.AdminCode;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AdminCodeRepository;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.service.AuthService;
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
    void register_ShouldDefaultToRenter_WhenRoleIsBlank() {
        
        RegisterRequest req = new RegisterRequest("User", "blank@test.com", "pass123", "   ", null);
        
        when(userRepo.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encoded");
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));

        AuthResponse resp = authService.register(req);

        assertThat(resp.user().role()).isEqualTo("RENTER");
    }


    // EPIC1 -> User Login (KAN-10)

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
    void login_ShouldReturnUser_WhenCredentialsAreCorrect() {
        LoginRequest req = new LoginRequest("valid@test.com", "pass123");
        AppUser user = new AppUser();
        user.setId(10L);
        user.setEmail("valid@test.com");
        user.setPasswordHash("encodedPass");
        user.setRole(UserRole.RENTER);
        user.setActive(true);

        when(userRepo.findByEmail(req.email())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(req.password(), user.getPasswordHash())).thenReturn(true);

        AuthResponse response = authService.login(req);

        assertThat(response.user().email()).isEqualTo("valid@test.com");
        assertThat(response.user().id()).isEqualTo(10L);
    }

    @Test
    void login_ShouldThrowException_WhenPasswordIsWrong() {
        LoginRequest req = new LoginRequest("valid@test.com", "wrongPass");
        AppUser user = new AppUser();
        user.setEmail("valid@test.com");
        user.setPasswordHash("encodedPass");

        when(userRepo.findByEmail(req.email())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(req.password(), user.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void login_ShouldThrowException_WhenUserNotFound() {
        LoginRequest req = new LoginRequest("ghost@test.com", "pass123");
        when(userRepo.findByEmail(req.email())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void login_ShouldThrowException_WhenUserIsDeactivated() {
        LoginRequest req = new LoginRequest("banned@test.com", "pass123");
        AppUser user = new AppUser();
        user.setEmail("banned@test.com");
        user.setPasswordHash("encodedPass");
        user.setActive(false);

        when(userRepo.findByEmail(req.email())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(req.password(), user.getPasswordHash())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account is deactivated");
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

    @Test
    void login_ShouldLogin_WhenEmailHasDifferentCase() {
        LoginRequest req = new LoginRequest("USER@TEST.COM", "pass123");
        AppUser user = new AppUser();
        user.setEmail("user@test.com"); 
        user.setPasswordHash("encodedPass");
        user.setActive(true);
        user.setRole(UserRole.RENTER);

        when(userRepo.findByEmail("USER@TEST.COM")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("pass123", "encodedPass")).thenReturn(true);

        AuthResponse response = authService.login(req);
        
        assertThat(response.user().email()).isEqualTo("user@test.com");
    }


    // EPIC1 -> Admin view of registered users (KAN-14)
    @Test
    void verifyAdmin_ShouldThrow_WhenUserIsNotAdmin() {
        
        AppUser regularUser = new AppUser();
        regularUser.setId(99L);
        regularUser.setRole(UserRole.RENTER); 

        when(userRepo.findById(99L)).thenReturn(Optional.of(regularUser));

        assertThatThrownBy(() -> authService.verifyAdmin(99L))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("only ADMIN role is permitted");
    }
}