package com.scoutscouts.unit;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.UserService;
import com.scoutscouts.web.dto.UserDtos.UserProfileResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServicePublicProfileUnitTest {

    @Mock
    private AuthService authService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void getUserPublicProfile_hidesPrivateFields_whenProfileIsPrivate() {
        AppUser user = new AppUser();
        user.setId(11L);
        user.setFullName("Privado");
        user.setEmail("privado@example.com");
        user.setRole(UserRole.OWNER);
        user.setPhone("999");
        user.setLocation("Lisboa");
        user.setBio("Bio secreta");
        user.setPrivateProfile(true);
        user.setMemberSince(LocalDate.now().minusYears(2));
        user.setAvgRating(BigDecimal.valueOf(4.2));
        user.setRatingCount(3);

        when(authService.getUserOrThrow(11L)).thenReturn(user);

        UserProfileResponse resp = userService.getUserPublicProfile(11L);

        assertThat(resp).isNotNull();
        assertThat(resp.id()).isEqualTo(11L);
        assertThat(resp.fullName()).isEqualTo("Privado");
        // Campos privados devem ser ocultos
        assertThat(resp.email()).isNull();
        assertThat(resp.phone()).isNull();
        assertThat(resp.bio()).isNull();
        // Localização pode permanecer visível conforme implementação
        assertThat(resp.location()).isEqualTo("Lisboa");
        assertThat(resp.privateProfile()).isTrue();
    }

    @Test
    void getUserPublicProfile_showsFields_whenProfileIsPublic() {
        AppUser user = new AppUser();
        user.setId(12L);
        user.setFullName("Publico");
        user.setEmail("publico@example.com");
        user.setRole(UserRole.RENTER);
        user.setPhone("111");
        user.setLocation("Porto");
        user.setBio("Bio aberta");
        user.setPrivateProfile(false);
        user.setMemberSince(LocalDate.now().minusMonths(6));
        user.setAvgRating(BigDecimal.valueOf(3.8));
        user.setRatingCount(5);

        when(authService.getUserOrThrow(12L)).thenReturn(user);

        UserProfileResponse resp = userService.getUserPublicProfile(12L);

        assertThat(resp).isNotNull();
        assertThat(resp.id()).isEqualTo(12L);
        assertThat(resp.fullName()).isEqualTo("Publico");
        // Campos públicos devem aparecer
        assertThat(resp.email()).isEqualTo("publico@example.com");
        assertThat(resp.phone()).isEqualTo("111");
        assertThat(resp.bio()).isEqualTo("Bio aberta");
        assertThat(resp.location()).isEqualTo("Porto");
        assertThat(resp.privateProfile()).isFalse();
    }
}