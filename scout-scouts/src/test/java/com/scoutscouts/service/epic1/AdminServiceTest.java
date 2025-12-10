package com.scoutscouts.service.epic1;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.service.AdminService;
import com.scoutscouts.service.AdminService.AdminUpdateUserRequest;
import com.scoutscouts.service.AdminService.UserResponse;
import com.scoutscouts.service.AuthService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private AppUserRepository userRepo;
    @Mock private AuthService authService;

    @InjectMocks private AdminService adminService;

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

        renter = new AppUser();
        renter.setId(3L);
        renter.setFullName("Maria Renter");
        renter.setEmail("renter@test.com");
        renter.setRole(UserRole.RENTER);
    }
    

    // EPIC1 -> Admin view of registered users (KAN-14)

    @Test
    void getAllUsers_ShouldFilterByName() {
        when(authService.getUserOrThrow(1L)).thenReturn(admin);
        when(userRepo.findAll()).thenReturn(Arrays.asList(owner, renter));

        List<UserResponse> result = adminService.getAllUsers(1L, null, "Maria", 0, 10);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).fullName()).isEqualTo("Maria Renter");
    }

    @Test
    void getAllUsers_ShouldFilterByRole() {
        when(authService.getUserOrThrow(1L)).thenReturn(admin);
        when(userRepo.findAll()).thenReturn(Arrays.asList(owner, renter));

        List<UserResponse> result = adminService.getAllUsers(1L, "OWNER", null, 0, 10);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).role()).isEqualTo("OWNER");
    }

    @Test
    void updateUser_ShouldDeactivateUser() {
        when(authService.getUserOrThrow(1L)).thenReturn(admin);
        when(authService.getUserOrThrow(2L)).thenReturn(owner);

        AdminUpdateUserRequest req = new AdminUpdateUserRequest(null, null, false);
        
        adminService.updateUser(1L, 2L, req);

        assertThat(owner.isActive()).isFalse();
        verify(userRepo).save(owner);
    }

    @Test
    void updateUser_ShouldThrow_WhenReactivatingUser() {
        owner.setActive(false); // Já desativado
        when(authService.getUserOrThrow(1L)).thenReturn(admin);
        when(authService.getUserOrThrow(2L)).thenReturn(owner);

        AdminUpdateUserRequest req = new AdminUpdateUserRequest(null, null, true); // Tentar ativar

        assertThatThrownBy(() -> adminService.updateUser(1L, 2L, req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Cannot reactivate user");
    }

    @Test
    void verifyAdmin_ShouldThrow_IfUserNotAdmin() {
        AppUser fake = new AppUser();
        fake.setRole(UserRole.RENTER);
        when(authService.getUserOrThrow(99L)).thenReturn(fake);

        assertThatThrownBy(() -> adminService.getPlatformStats(99L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Admin access required");
    }
}