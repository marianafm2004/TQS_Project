package com.scoutscouts.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.scoutscouts.model.UserRole;
import static org.mockito.Mockito.never;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.UserDtos.ChangePasswordRequest;
import com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest;
import com.scoutscouts.web.dto.UserDtos.UserProfileResponse;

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
        user.setFullName("Original Name"); 
        user.setEmail("user@test.com");    
        user.setPasswordHash("oldHash");   
        user.setRole(com.scoutscouts.model.UserRole.RENTER);
        user.setPhone("123");
        user.setLocation("Lisbon");
        user.setBio("Hello");
        user.setPrivateProfile(false);
        user.setMemberSince(LocalDate.now());
        user.setAvgRating(BigDecimal.valueOf(5.0));
        user.setRatingCount(1);
        user.setNotificationsEnabled(true); 
    }
    

    // EPIC1 -> Edit Owner Profile (KAN-12)

    @Test
    void updateProfile_shouldPersistProvidedFields() {
        UpdateProfileRequest req = new UpdateProfileRequest(
            "New Name", "999", "Porto", "New Bio", false, true
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));

        UserProfileResponse resp = userService.updateProfile(1L, req);

        assertThat(resp.fullName()).isEqualTo("New Name");
        assertThat(resp.location()).isEqualTo("Porto");
        assertThat(resp.privateProfile()).isTrue();
        
        verify(userRepo).save(user);
    }

    @Test
    void updateProfile_ShouldUpdateFields() {
        UpdateProfileRequest req = new UpdateProfileRequest(
            "New Name", "999", "Porto", "New Bio", false, true
        );
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));

        UserProfileResponse resp = userService.updateProfile(1L, req);

        assertThat(resp.fullName()).isEqualTo("New Name");
        assertThat(resp.phone()).isEqualTo("999");
        assertThat(resp.location()).isEqualTo("Porto");
        assertThat(resp.bio()).isEqualTo("New Bio");
        assertThat(resp.privateProfile()).isTrue();
        
        verify(userRepo).save(user);
    }

     @Test
    void updateProfile_ShouldIgnoreNullFields() {
        UpdateProfileRequest req = new UpdateProfileRequest(
            null, null, "   ", null, null, null
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));

        UserProfileResponse resp = userService.updateProfile(1L, req);

        assertThat(resp.fullName()).isEqualTo("Original Name"); 
        assertThat(resp.location()).isEqualTo("Lisbon");      
    }

    @Test
    void updateProfile_ShouldNotUpdateName_WhenNameIsOnlySpaces() {
        UpdateProfileRequest req = new UpdateProfileRequest("   ", "999", "Porto", "Bio", false, true);
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));
        
        UserProfileResponse resp = userService.updateProfile(1L, req);
        
        assertThat(resp.fullName()).isEqualTo("Original Name"); // Não mudou
    }

    @Test
    void updateProfile_ShouldNotUpdateLocation_WhenLocationIsOnlySpaces() {
        UpdateProfileRequest req = new UpdateProfileRequest("New Name", "999", "   ", "Bio", false, true);
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));
        
        UserProfileResponse resp = userService.updateProfile(1L, req);
        
        assertThat(resp.location()).isEqualTo("Lisbon"); 
    }

    @Test
    void getProfile_shouldReturnProfileResponse() {
        when(authService.getUserOrThrow(1L)).thenReturn(user);

        UserProfileResponse resp = userService.getProfile(1L);

        assertThat(resp).isNotNull();
        assertThat(resp.id()).isEqualTo(1L);
        assertThat(resp.email()).isEqualTo("user@test.com"); 
        assertThat(resp.fullName()).isEqualTo("Original Name");
    }

    @Test
    void getProfile_ShouldReturnFullDetails() {
        when(authService.getUserOrThrow(1L)).thenReturn(user);

        UserProfileResponse resp = userService.getProfile(1L);

        assertThat(resp.email()).isEqualTo("user@test.com"); 
        assertThat(resp.fullName()).isEqualTo("Original Name");
    }

    @Test
    void getUserPublicProfile_ShouldReturnZeroRating_WhenRatingIsNull() {
        user.setPrivateProfile(true);
        user.setAvgRating(null); 
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);

        UserProfileResponse resp = userService.getUserPublicProfile(1L);

        assertThat(resp.avgRating()).isEqualTo(0.0);
    }

    @Test
    void changePassword_ShouldThrow_WhenNewPasswordIsNull() {
        ChangePasswordRequest req = new ChangePasswordRequest("oldPass", null);
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(passwordEncoder.matches("oldPass", "oldHash")).thenReturn(true);

        assertThatThrownBy(() -> userService.changePassword(1L, req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("New password must be at least 6 characters");
    }

    @Test
    void updateProfile_ShouldSkipLogic_WhenFieldsAreBlankOrNull() {
        UpdateProfileRequest req = new UpdateProfileRequest(
            "Name", 
            "",      
            "   ",    
            null,     
            null, 
            null
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(userRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        userService.updateProfile(1L, req);

        assertThat(user.getPhone()).isEqualTo("123");       
        assertThat(user.getLocation()).isEqualTo("Lisbon"); 
    }

    @Test
    void getUserProfile_ShouldReturnData_WhenCalled() {
        when(authService.getUserOrThrow(1L)).thenReturn(user);

        UserProfileResponse response = userService.getUserProfile(1L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
    }

    @Test
    void changePassword_ShouldSaveUser_WhenEverythingIsValid() {
        ChangePasswordRequest req = new ChangePasswordRequest("oldPass", "newPass123");
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(passwordEncoder.matches("oldPass", "oldHash")).thenReturn(true); 
        when(passwordEncoder.encode("newPass123")).thenReturn("newHashEncoded");

        userService.changePassword(1L, req);

        verify(userRepo).save(user);
        assertThat(user.getPasswordHash()).isEqualTo("newHashEncoded");
    }

    @Test
    void changePassword_ShouldThrow_WhenCurrentPasswordIsWrong() {
        ChangePasswordRequest req = new ChangePasswordRequest("wrongPass", "newPass123");
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(passwordEncoder.matches("wrongPass", "oldHash")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(1L, req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Current password is incorrect");
    }

    @Test
    void changePassword_ShouldThrow_WhenNewPasswordIsTooShort() {
        ChangePasswordRequest req = new ChangePasswordRequest("oldPass", "12345"); 
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(passwordEncoder.matches("oldPass", "oldHash")).thenReturn(true);

        assertThatThrownBy(() -> userService.changePassword(1L, req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("New password must be at least 6 characters");
    }

    @Test
    void updateProfile_ShouldIgnoreNullOrBlankFields() {
        Long userId = 1L;
        AppUser existingUser = new AppUser();
        existingUser.setId(userId);
        existingUser.setLocation("Old Location");
        existingUser.setBio("Old Bio");
        existingUser.setRole(com.scoutscouts.model.UserRole.RENTER);
        existingUser.setMemberSince(java.time.LocalDate.now());

        com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest req = 
            new com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest(
                "Same Name", "123", null, "   ", null, null
            );

        when(authService.getUserOrThrow(userId)).thenReturn(existingUser);
        when(userRepo.save(any(AppUser.class))).thenReturn(existingUser);

        userService.updateProfile(userId, req);

        assertThat(existingUser.getLocation()).isEqualTo("Old Location");
        assertThat(existingUser.getBio()).isEqualTo("Old Bio");
    }

    @Test
    void updateProfile_ShouldUpdateValidFields() {
        Long userId = 1L;
        AppUser existingUser = new AppUser();
        existingUser.setId(userId);
        existingUser.setRole(com.scoutscouts.model.UserRole.RENTER);
        existingUser.setMemberSince(java.time.LocalDate.now());

        com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest req = 
            new com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest(
                "New Name", "999999", "New Location", "New Bio", true, false
            );

        when(authService.getUserOrThrow(userId)).thenReturn(existingUser);
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArguments()[0]);

        userService.updateProfile(userId, req);

        assertThat(existingUser.getLocation()).isEqualTo("New Location");
        assertThat(existingUser.getBio()).isEqualTo("New Bio");
        assertThat(existingUser.getFullName()).isEqualTo("New Name");
    }


    // EPIC1 -> Edit Renter Profile (KAN-115)

    @Test
    void updateProfile_ShouldUpdateRenterSpecificInfo() {
        user.setRole(com.scoutscouts.model.UserRole.RENTER);
        user.setBio("Sou novo aqui");
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));

        UpdateProfileRequest req = new UpdateProfileRequest(
            "Renter Fiável", 
            "912345678", 
            "Coimbra", 
            "Estudante responsável à procura de tenda", 
            false, 
            true
        );

        UserProfileResponse resp = userService.updateProfile(1L, req);

        assertThat(resp.fullName()).isEqualTo("Renter Fiável");
        assertThat(resp.bio()).isEqualTo("Estudante responsável à procura de tenda");
        assertThat(resp.location()).isEqualTo("Coimbra");
        
        verify(userRepo).save(user);
    }

    @Test
    void updateProfile_ShouldKeepRenterRole_AfterUpdate() {
        user.setRole(com.scoutscouts.model.UserRole.RENTER);
        when(authService.getUserOrThrow(1L)).thenReturn(user);
        when(userRepo.save(any(AppUser.class))).thenAnswer(i -> i.getArgument(0));

        UpdateProfileRequest req = new UpdateProfileRequest(
            "Novo Nome", "123", "Lisboa", "Bio", false, true
        );

        userService.updateProfile(1L, req);

        assertThat(user.getRole()).isEqualTo(com.scoutscouts.model.UserRole.RENTER);
    }


    // EPIC1 -> Admin view of registered users (KAN-14)

    @Test
    void getUserPublicProfile_ShouldShowFullDetails_WhenProfileIsNotPrivate() {
        user.setPrivateProfile(false);
        user.setAvgRating(null);
        
        when(authService.getUserOrThrow(1L)).thenReturn(user);

        UserProfileResponse resp = userService.getUserPublicProfile(1L);

        assertThat(resp.email()).isEqualTo("user@test.com");
        assertThat(resp.privateProfile()).isFalse();
        assertThat(resp.avgRating()).isEqualTo(0.0);
    }

    @Test
    void toProfileResponse_ShouldHandleNullRating_Correctly() {
        user.setAvgRating(null);
        when(authService.getUserOrThrow(1L)).thenReturn(user);

        UserProfileResponse resp = userService.getProfile(1L);

        assertThat(resp.avgRating()).isEqualTo(0.0);
    }



    // EPIC4 -> Admmin deactivate user account (KAN-15)

    @Test
    void setUserActiveStatus_ShouldDeactivateUser_WhenAuthorized() {
        
        Long adminId = 1L;
        Long targetUserId = 2L; 
        AppUser adminUser = new AppUser(); 
        adminUser.setId(adminId); 
        adminUser.setRole(UserRole.ADMIN);

        user.setId(targetUserId); 
        user.setActive(true);
        
        when(authService.getUserOrThrow(adminId)).thenReturn(adminUser); 
        when(userRepo.findById(targetUserId)).thenReturn(Optional.of(user));

        userService.setUserActiveStatus(adminId, targetUserId, false);

        assertThat(user.isActive()).isFalse();
        verify(userRepo).save(user);
    }

    @Test
    void setUserActiveStatus_ShouldThrow_WhenAdminDeactivatesSelf() {
        AppUser adminUser = new AppUser(); adminUser.setId(1L); adminUser.setRole(UserRole.ADMIN);
        
        when(authService.getUserOrThrow(1L)).thenReturn(adminUser);
        when(userRepo.findById(1L)).thenReturn(Optional.of(adminUser));

        assertThatThrownBy(() -> userService.setUserActiveStatus(1L, 1L, false))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("cannot deactivate their own account");
            
        verify(userRepo, never()).save(any());
    }

    @Test
    void getProfile_ShouldHandleNullAvgRating_Gracefully() {
        Long userId = 2L;
        AppUser newbie = new AppUser();
        newbie.setId(userId);
        newbie.setAvgRating(null); 
        newbie.setRole(com.scoutscouts.model.UserRole.RENTER);
        newbie.setMemberSince(java.time.LocalDate.now());

        when(authService.getUserOrThrow(userId)).thenReturn(newbie);

        com.scoutscouts.web.dto.UserDtos.UserProfileResponse response = 
            userService.getProfile(userId);

        assertThat(response).isNotNull();
        assertThat(response.avgRating()).isEqualTo(0.0);
    }
}
