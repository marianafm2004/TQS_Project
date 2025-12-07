package com.scoutscouts.performance;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemStatus;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ItemLoadTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AppUserRepository userRepo;
    @Autowired private ItemRepository itemRepo;

    private AppUser owner;

    @BeforeEach
    void setUp() {
        itemRepo.deleteAll();
        userRepo.deleteAll();

        owner = new AppUser();
        owner.setFullName("Load Test Owner");
        owner.setEmail("load-owner@test.com");
        owner.setPasswordHash("hash");
        owner.setRole(UserRole.OWNER);
        owner = userRepo.save(owner);

        // Seed a bunch of items
        for (int i = 0; i < 50; i++) {
            Item item = new Item();
            item.setOwner(owner);
            item.setName("Load Item " + i);
            item.setPricePerDay(new BigDecimal("10.00"));
            item.setStatus(ItemStatus.AVAILABLE);
            item.setVisible(true);
            itemRepo.save(item);
        }
    }

    @Test
    void listAllVisible_shouldHandleManyItems() throws Exception {
        mockMvc.perform(get("/api/items")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(50)));
    }
}