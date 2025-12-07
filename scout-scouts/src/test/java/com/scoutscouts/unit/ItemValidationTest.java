package com.scoutscouts.unit;

import com.scoutscouts.model.*;
import com.scoutscouts.web.dto.ItemDtos.ItemRequest;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ItemValidationTest {
    
    @Test
    void testItemCreation_ValidData_Success() {
        ItemRequest request = new ItemRequest(
            "Tenda 4 pessoas",              // name
            "Descrição válida",             // description
            "Lisboa",                       // location
            "Excelente",                    // condition
            new BigDecimal("15.00"),        // pricePerDay
            1L,                             // categoryId
            "Camping",                      // category
            ItemStatus.AVAILABLE,           // status
            true,                           // visible
            List.of("image1.jpg", "image2.jpg"), // imageUrls
            List.of(new AvailabilityPeriod( // availabilityPeriods
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(7)
            ))
        );
        
        assertNotNull(request);
        assertEquals("Tenda 4 pessoas", request.name());
        assertTrue(request.pricePerDay().compareTo(BigDecimal.ZERO) > 0);
    }
    
    @Test
    void testItemCreation_InvalidPrice_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            new ItemRequest(
                "Item inválido",            // name
                "Descrição",                // description
                "Lisboa",                   // location
                "Bom",                      // condition
                BigDecimal.ZERO,            // Preço inválido
                1L,                         // categoryId
                "Camping",                  // category
                ItemStatus.AVAILABLE,       // status
                true,                       // visible
                List.of("img.jpg"),         // imageUrls
                List.of()                   // availabilityPeriods
            );
        });
    }
    
    @Test
    void testAvailabilityPeriod_ValidDates_Success() {
        AvailabilityPeriod period = new AvailabilityPeriod(
            LocalDate.of(2024, 12, 1),
            LocalDate.of(2024, 12, 10)
        );
        
        assertTrue(period.endDate().isAfter(period.startDate()));
        assertFalse(period.endDate().isBefore(period.startDate()));
    }
    
    @Test
    void testAvailabilityPeriod_InvalidDates_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            new AvailabilityPeriod(
                LocalDate.of(2024, 12, 10), // End
                LocalDate.of(2024, 12, 1)   // Start - invertido!
            );
        });
    }
    
    @Test
    void testItemStatus_Transitions_Valid() {
        // Testar transições de status válidas
        Item item = new Item();
        item.setStatus(ItemStatus.AVAILABLE);
        
        // De AVAILABLE para INACTIVE é válido
        item.setStatus(ItemStatus.INACTIVE);
        assertEquals(ItemStatus.INACTIVE, item.getStatus());
        
        // De INACTIVE para AVAILABLE é válido
        item.setStatus(ItemStatus.AVAILABLE);
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
    }
}