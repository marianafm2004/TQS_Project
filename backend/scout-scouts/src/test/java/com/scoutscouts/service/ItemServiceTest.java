package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.repository.ItemImageRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock
    private ItemRepository itemRepo;

    @Mock
    private AuthService authService;

    @InjectMocks
    private ItemService itemService;

    @Mock
    private ItemImageRepository itemImageRepo;

    @Mock
    private ItemAvailabilityRepository availabilityRepo;

    private AppUser adminUser;
    private AppUser owner;

    @BeforeEach
    void setUp() {
        // 1. Configurar Admin comum
        adminUser = new AppUser();
        adminUser.setId(1L);
        adminUser.setRole(UserRole.ADMIN);

        // 2. Configurar Owner comum (para evitar NullPointers nos itens)
        owner = new AppUser();
        owner.setId(10L);
        owner.setFullName("Dono dos Itens");
    }

   
    // EPIC4 -> Admin monitor equipment listings (KNA-28)

    @Test
    void getAllItemsForAdmin_ShouldReturnEverything() {
        // Mock da segurança
        when(authService.getUserOrThrow(adminUser.getId())).thenReturn(adminUser);

        // Setup: Itens usando o 'owner' criado no BeforeEach
        Item item1 = new Item(); 
        item1.setId(100L); 
        item1.setName("Safe Item"); 
        item1.setVisible(true);
        item1.setOwner(owner);

        Item item2 = new Item(); 
        item2.setId(200L); 
        item2.setName("Suspicious Item"); 
        item2.setVisible(false);
        item2.setOwner(owner);

        when(itemRepo.findAll()).thenReturn(List.of(item1, item2));

        // Executar
        List<ItemSummary> results = itemService.getAllItemsForAdmin(adminUser.getId());

        // Verificar
        assertThat(results).hasSize(2);
        assertThat(results).extracting("name")
            .contains("Safe Item", "Suspicious Item");
        assertThat(results).extracting("ownerName")
            .contains("Dono dos Itens");
            
        verify(itemRepo).findAll();
    }
}