package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.UserDtos.ChangePasswordRequest;
import com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest;
import com.scoutscouts.web.dto.UserDtos.UserProfileResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTest {

    @Mock
    private AppUserRepository userRepo;

    @Mock
    private AuthService authService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private AppUser user;

    @BeforeEach
    void setUp() {
        user = new AppUser();
        user.setId(1L);
        user.setFullName("João Silva");
        user.setEmail("joao@example.com");
        user.setPasswordHash("old-hash");
        user.setRole(com.scoutscouts.model.UserRole.RENTER);
        user.setMemberSince(LocalDate.now().minusYears(1));
        user.setAvgRating(BigDecimal.valueOf(4.5));
        user.setRatingCount(10);
    }

    @Test
    void getProfile_shouldReturnProfileResponse() {
        when(authService.getUserOrThrow(1L)).thenReturn(user);

        UserProfileResponse resp = userService.getProfile(1L);

        assertThat(resp).isNotNull();
        assertThat(resp.id()).isEqualTo(1L);
        assertThat(resp.email()).isEqualTo("joao@example.com");
        assertThat(resp.fullName()).isEqualTo("João Silva");
    }

    @Test
    void changePassword_shouldThrow_whenCurrentIncorrect() {
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

        ChangePasswordRequest req = mock(ChangePasswordRequest.class);
        when(req.currentPassword()).thenReturn("wrong");
        when(req.newPassword()).thenReturn("newpass123");

        assertThatThrownBy(() -> userService.changePassword(1L, req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Current password is incorrect");
        verify(userRepo, never()).save(any());
    }

    @Test
    void changePassword_shouldEncodeAndSave_whenValid() {
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(passwordEncoder.matches("oldpass", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("newpass123")).thenReturn("new-hash");

        ChangePasswordRequest req = mock(ChangePasswordRequest.class);
        when(req.currentPassword()).thenReturn("oldpass");
        when(req.newPassword()).thenReturn("newpass123");

        userService.changePassword(1L, req);

        verify(passwordEncoder).encode("newpass123");
        verify(userRepo).save(user);
        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
    }

    @Test
    void updateProfile_shouldPersistProvidedFields() {
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        UpdateProfileRequest req = mock(UpdateProfileRequest.class);
        when(req.fullName()).thenReturn("João Novo");
        when(req.phone()).thenReturn("123456789");
        when(req.location()).thenReturn("Porto");
        when(req.bio()).thenReturn("Bio nova");
        when(req.notificationsEnabled()).thenReturn(Boolean.FALSE);
        when(req.privateProfile()).thenReturn(Boolean.TRUE);

        when(userRepo.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserProfileResponse resp = userService.updateProfile(1L, req);

        assertThat(resp.fullName()).isEqualTo("João Novo");
        assertThat(resp.phone()).isEqualTo("123456789");
        assertThat(resp.location()).isEqualTo("Porto");
        assertThat(resp.bio()).isEqualTo("Bio nova");
        assertThat(resp.privateProfile()).isTrue();
        verify(userRepo).save(any(AppUser.class));
    }
}