package com.scoutscouts.service.epic1;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.UserService;
import com.scoutscouts.web.dto.AdminDtos.AdminUserSummary;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private AppUserRepository userRepo;
    @Mock private AuthService authService;
    @Mock private PasswordEncoder passwordEncoder; 

    @InjectMocks private UserService userService;

    private AppUser admin;
    private AppUser owner;
    private AppUser renter;

    @BeforeEach
    void setUp() {
        admin = new AppUser();
        admin.setId(1L);
        admin.setRole(UserRole.ADMIN);

        owner = new AppUser();
        owner.setId(2L);
        owner.setFullName("João Owner");
        owner.setEmail("owner@test.com");
        owner.setRole(UserRole.OWNER);
        owner.setActive(true);
        owner.setMemberSince(LocalDate.now());

        renter = new AppUser();
        renter.setId(3L);
        renter.setFullName("Maria Renter");
        renter.setRole(UserRole.RENTER);
        renter.setActive(true);
        renter.setMemberSince(LocalDate.now());
    }
    
    // EPIC1 -> Admin view of registered users (KAN-14)

    @Test
    void getAllUsers_ShouldReturnAllUsers() {
        doNothing().when(authService).verifyAdmin(1L);
        
        when(userRepo.findAll()).thenReturn(Arrays.asList(owner, renter));

        List<AdminUserSummary> result = userService.getAllUsers(1L);

        assertThat(result).hasSize(2);
        assertThat(result.stream().map(AdminUserSummary::fullName))
            .containsExactlyInAnyOrder("João Owner", "Maria Renter");
    }

    @Test
    void setUserActiveStatus_ShouldUpdateStatus() {
        doNothing().when(authService).verifyAdmin(1L);
        when(userRepo.findById(2L)).thenReturn(Optional.of(owner));

        userService.setUserActiveStatus(1L, 2L, false);

        assertThat(owner.isActive()).isFalse();
        verify(userRepo).save(owner);
    }

    @Test
    void setUserActiveStatus_ShouldThrow_WhenDeactivatingSelf() {
        doNothing().when(authService).verifyAdmin(1L);
        when(userRepo.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userService.setUserActiveStatus(1L, 1L, false))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot deactivate their own account");
    }
}