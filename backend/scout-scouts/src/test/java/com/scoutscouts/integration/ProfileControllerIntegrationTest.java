package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest;
import com.scoutscouts.web.dto.UserDtos.UserProfileResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 * KAN-21 View equipment details
 *
 * Owner profile fields are used/visible in item details (ownerName/contact context),
 * so profile correctness supports KAN-21 user experience.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProfileControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppUserRepository userRepo;

    private AppUser owner;
    private AppUser other;

    @BeforeEach
    void setUp() {
        userRepo.deleteAll();

        owner = new AppUser();
        owner.setFullName("Profile Owner");
        owner.setEmail("profile.owner@test");
        owner.setPasswordHash("hash");
        owner.setRole(UserRole.OWNER);
        owner = userRepo.save(owner);

        other = new AppUser();
        other.setFullName("Other User");
        other.setEmail("other@test");
        other.setPasswordHash("hash");
        other.setRole(UserRole.RENTER);
        other = userRepo.save(other);
    }

    @Test
    void owner_canUpdateProfile_andGetUpdatedProfile() throws Exception {
        UpdateProfileRequest update = new UpdateProfileRequest(
                "Owner New",
                "999999999",
                "Lisbon",
                "Owner bio",
                Boolean.TRUE,
                Boolean.FALSE
        );

        mockMvc.perform(put("/api/users/me")
                        .header("X-User-Id", owner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk());

        String resp = mockMvc.perform(get("/api/users/{id}/profile", owner.getId())
                        .header("X-User-Id", owner.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        UserProfileResponse profile = objectMapper.readValue(resp, UserProfileResponse.class);
        assertThat(profile.fullName()).isEqualTo("Owner New");
        assertThat(profile.phone()).isEqualTo("999999999");
        assertThat(profile.location()).isEqualTo("Lisbon");
    }

    @Test
    void updateUserById_requiresSameUser_returnsForbidden() throws Exception {
        UpdateProfileRequest update = new UpdateProfileRequest(
                "Hacker",
                "111",
                "Nowhere",
                "bio",
                Boolean.FALSE,
                Boolean.FALSE
        );

        mockMvc.perform(put("/api/users/{userId}", owner.getId())
                        .header("X-User-Id", other.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isForbidden());
    }
}
