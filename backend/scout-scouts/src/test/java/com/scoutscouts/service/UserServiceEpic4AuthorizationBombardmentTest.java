// src/test/java/com/scoutscouts/service/UserServiceEpic4AuthorizationBombardmentTest.java
package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * EPIC 4 - Admin Backoffice and Monitoring (Week 4)
 *
 * KAN-15 Admin deactivate user account
 */
@ExtendWith(MockitoExtension.class)
class UserServiceEpic4AuthorizationBombardmentTest {

    @Mock private AppUserRepository userRepo;
    @Mock private AuthService authService;

    @InjectMocks private UserService userService;

    private AppUser target;

    @BeforeEach
    void setUp() {
        target = new AppUser();
        target.setId(2L);
        target.setActive(true);
        target.setMemberSince(LocalDate.now());
    }

    @Test
    void setUserActiveStatus_shouldThrow_whenCallerIsNotAdmin() {
        // KAN-15
        // Your UserService is expected to call authService.verifyAdmin(adminId)
        doThrow(new IllegalStateException("only ADMIN role is permitted"))
            .when(authService).verifyAdmin(10L);

        assertThatThrownBy(() -> userService.setUserActiveStatus(10L, target.getId(), false))
            .isInstanceOf(RuntimeException.class);

        verify(userRepo, never()).findById(anyLong());
        verify(userRepo, never()).save(any());
    }

    @Test
    void setUserActiveStatus_shouldThrow_whenTargetUserDoesNotExist() {
        // KAN-15
        doNothing().when(authService).verifyAdmin(1L);
        when(userRepo.findById(target.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.setUserActiveStatus(1L, target.getId(), false))
            .isInstanceOf(RuntimeException.class);

        verify(userRepo, never()).save(any());
    }
}
