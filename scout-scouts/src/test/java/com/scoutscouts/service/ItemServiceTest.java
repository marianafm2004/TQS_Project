package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ItemDtos.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {
    
    @Mock private ItemRepository itemRepo;
    @Mock private CategoryRepository categoryRepo;
    @Mock private ItemImageRepository itemImageRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;
    @Mock private ItemVersionRepository versionRepo;
    @Mock private AuthService authService;
    
    @InjectMocks private ItemService itemService;
    
    private AppUser testOwner;
    private Item testItem;
    private Category testCategory;
    
    @BeforeEach
    void setUp() {
        testOwner = new AppUser();
        testOwner.setId(1L);
        testOwner.setFullName("Test Owner");
        testOwner.setRole(UserRole.OWNER);
        
        testCategory = new Category();
        testCategory.setId(1L);
        testCategory.setName("Tents");
        
        testItem = new Item();
        testItem.setId(100L);
        testItem.setOwner(testOwner);
        testItem.setName("Test Tent");
        testItem.setPricePerDay(new BigDecimal("15.00"));
        testItem.setStatus(ItemStatus.AVAILABLE);
        testItem.setVisible(true);
    }
    
    @Test
    void testCreateItem_ValidRequest_Success() {
        // Arrange
        ItemRequest request = new ItemRequest(
            "New Tent",
            "Test description",
            "Lisbon",
            "Excellent",
            new BigDecimal("20.00"),
            1L,
            "Tents",
            ItemStatus.AVAILABLE,
            true,
            Arrays.asList("img1.jpg", "img2.jpg"),
            Arrays.asList(
                new AvailabilityPeriod(
                    LocalDate.now().plusDays(1),
                    LocalDate.now().plusDays(10)
                )
            )
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(categoryRepo.findById(1L)).thenReturn(Optional.of(testCategory));
        
        // Captura o item que foi salvo
        ArgumentCaptor<Item> itemCaptor = ArgumentCaptor.forClass(Item.class);
        
        when(itemRepo.save(itemCaptor.capture())).thenAnswer(invocation -> {
            Item item = invocation.getArgument(0);
            item.setId(101L);
            return item;
        });
        
        // Mock para getItem() - retorna o item capturado com o ID definido
        when(itemRepo.findById(101L)).thenAnswer(invocation -> {
            Item savedItem = itemCaptor.getValue();
            savedItem.setId(101L);
            return Optional.of(savedItem);
        });
        
        when(itemImageRepo.findByItemOrderBySortOrderAsc(any(Item.class))).thenReturn(new ArrayList<>());
        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
            .thenReturn(new ArrayList<>());
        
        // Act
        ItemDetails result = itemService.createItem(1L, request);
        
        // Assert
        assertNotNull(result);
        assertEquals("New Tent", result.name());
        assertEquals("Test description", result.description());
        assertEquals(new BigDecimal("20.00"), result.pricePerDay());
        verify(itemRepo, times(1)).save(any(Item.class));
        verify(itemImageRepo, times(2)).save(any(ItemImage.class));
        verify(availabilityRepo, times(1)).save(any(ItemAvailability.class));
    }
    
    @Test
    void testCreateItem_InvalidPrice_ThrowsException() {
        // Arrange & Act & Assert
        // A exceção é lançada NO CONSTRUTOR do ItemRequest
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            new ItemRequest(
                "New Tent",
                "Test",
                "Lisbon",
                "Excellent",
                new BigDecimal("0.00"),  // Preço ZERO - construtor rejeita!
                1L,
                "Tents",
                ItemStatus.AVAILABLE,
                true,
                Arrays.asList("img.jpg"),
                Arrays.asList()
            );
        });
        
        assertEquals("Price must be positive", exception.getMessage());
        
        // Não precisa de chamar createItem porque a exceção já foi lançada!
    }
    
    @Test
    void testCreateItem_NoImages_ThrowsException() {
        // Arrange
        ItemRequest request = new ItemRequest(
            "New Tent",                       // name
            "Test",                           // description
            "Lisbon",                         // location
            "Excellent",                      // condition
            new BigDecimal("20.00"),          // pricePerDay
            1L,                               // categoryId
            "Tents",                          // category
            ItemStatus.AVAILABLE,             // status
            true,                             // visible
            null,                             // imageUrls nulo
            Arrays.asList()                   // availabilityPeriods
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        
        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            itemService.createItem(1L, request);
        });
        
        assertEquals("At least one image is required", exception.getMessage());
    }
    
    @Test
    void testCreateItem_EmptyImages_ThrowsException() {
        // Arrange
        ItemRequest request = new ItemRequest(
            "New Tent",                       // name
            "Test",                           // description
            "Lisbon",                         // location
            "Excellent",                      // condition
            new BigDecimal("20.00"),          // pricePerDay
            1L,                               // categoryId
            "Tents",                          // category
            ItemStatus.AVAILABLE,             // status
            true,                             // visible
            new ArrayList<>(),                // imageUrls vazio
            Arrays.asList()                   // availabilityPeriods
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        
        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            itemService.createItem(1L, request);
        });
        
        assertEquals("At least one image is required", exception.getMessage());
    }
    
    @Test
    void testUpdateItem_OwnerUpdates_Success() {
        // Arrange
        ItemRequest request = new ItemRequest(
            "Updated Tent",                   // name
            "Updated description",            // description
            "Porto",                          // location
            "Good",                           // condition
            new BigDecimal("25.00"),          // pricePerDay
            1L,                               // categoryId
            "Tents",                          // category
            ItemStatus.AVAILABLE,             // status
            true,                             // visible
            Arrays.asList("new-img.jpg"),     // imageUrls
            Arrays.asList()                   // availabilityPeriods
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(categoryRepo.findById(1L)).thenReturn(Optional.of(testCategory));
        
        // Mocks para getItem() que é chamado no final
        when(itemImageRepo.findByItemOrderBySortOrderAsc(testItem)).thenReturn(new ArrayList<>());
        when(availabilityRepo.findByItemAndStatus(testItem, AvailabilityStatus.AVAILABLE))
            .thenReturn(new ArrayList<>());
        
        // Act
        ItemDetails result = itemService.updateItem(1L, 100L, request);
        
        // Assert
        assertNotNull(result);
        assertEquals("Updated Tent", testItem.getName());
        assertEquals(new BigDecimal("25.00"), testItem.getPricePerDay());
        assertEquals("Porto", testItem.getLocation());
        verify(itemRepo, times(1)).save(testItem);
    }
    
    @Test
    void testUpdateItem_NonOwnerAttempt_ThrowsException() {
        // Arrange
        AppUser differentOwner = new AppUser();
        differentOwner.setId(2L);
        differentOwner.setFullName("Different Owner");
        
        ItemRequest request = new ItemRequest(
            "Hack",                           // name
            "",                               // description
            "",                               // location
            "",                               // condition
            BigDecimal.ONE,                   // pricePerDay
            null,                             // categoryId
            null,                             // category
            ItemStatus.AVAILABLE,             // status
            true,                             // visible
            List.of("img.jpg"),               // imageUrls
            List.of()                         // availabilityPeriods
        );
        
        when(authService.getUserOrThrow(2L)).thenReturn(differentOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        
        // Act & Assert
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            itemService.updateItem(2L, 100L, request);
        });
        
        assertEquals("Not your item", exception.getMessage());
    }
    
    @Test
    void testDeleteItem_SoftDelete_Success() {
        // Arrange
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        
        // Act
        itemService.deleteItem(1L, 100L);
        
        // Assert
        assertEquals(ItemStatus.INACTIVE, testItem.getStatus());
        assertFalse(testItem.isVisible());
        verify(itemRepo, times(1)).save(testItem);
        verify(versionRepo, times(1)).save(any(ItemVersion.class));
    }
    
    @Test
    void testToggleVisibility_HideItem_Success() {
        // Arrange
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        
        // Act
        itemService.toggleVisibility(1L, 100L, false);
        
        // Assert
        assertFalse(testItem.isVisible());
        assertEquals(ItemStatus.INACTIVE, testItem.getStatus());
        verify(itemRepo, times(1)).save(testItem);
    }
    
    @Test
    void testToggleVisibility_ShowItem_Success() {
        // Arrange
        testItem.setVisible(false);
        testItem.setStatus(ItemStatus.INACTIVE);
        
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        
        // Act
        itemService.toggleVisibility(1L, 100L, true);
        
        // Assert
        assertTrue(testItem.isVisible());
        assertEquals(ItemStatus.AVAILABLE, testItem.getStatus());
        verify(itemRepo, times(1)).save(testItem);
    }
    
    @Test
    void testGetItem_ExistingItem_ReturnsDetails() {
        // Arrange
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(itemImageRepo.findByItemOrderBySortOrderAsc(testItem)).thenReturn(new ArrayList<>());
        when(availabilityRepo.findByItemAndStatus(testItem, AvailabilityStatus.AVAILABLE))
            .thenReturn(new ArrayList<>());
        
        // Act
        ItemDetails result = itemService.getItem(100L);
        
        // Assert
        assertNotNull(result);
        assertEquals("Test Tent", result.name());
        assertEquals(new BigDecimal("15.00"), result.pricePerDay());
    }
    
    @Test
    void testGetItem_NonExistingItem_ThrowsException() {
        // Arrange
        when(itemRepo.findById(999L)).thenReturn(Optional.empty());
        
        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            itemService.getItem(999L);
        });
        
        assertEquals("Item not found", exception.getMessage());
    }
}