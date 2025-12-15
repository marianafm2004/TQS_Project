package com.scoutscouts.unit;

import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemStatus;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import com.scoutscouts.web.dto.ItemDtos.ItemRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 * KAN-16 Add equipment listing
 * KAN-17 Set equipment availability and price
 *
 * Focus: DTO-level validation (compact constructors).
 */
class ItemValidationTest {

    @Test
    void testItemCreation_ValidData_Success() {
        ItemRequest request = new ItemRequest(
                "Tenda 4 pessoas",
                "Descrição válida",
                "Lisboa",
                "Excelente",
                new BigDecimal("15.00"),
                1L,
                "Camping",
                ItemStatus.AVAILABLE,
                true,
                List.of("image1.jpg", "image2.jpg"),
                List.of(new AvailabilityPeriod(LocalDate.now().plusDays(1), LocalDate.now().plusDays(7)))
        );

        assertNotNull(request);
        assertEquals("Tenda 4 pessoas", request.name());
        assertTrue(request.pricePerDay().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void testItemCreation_InvalidPrice_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            new ItemRequest(
                    "Item inválido",
                    "Descrição",
                    "Lisboa",
                    "Bom",
                    BigDecimal.ZERO,
                    1L,
                    "Camping",
                    ItemStatus.AVAILABLE,
                    true,
                    List.of("img.jpg"),
                    List.of()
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
                    LocalDate.of(2024, 12, 10),
                    LocalDate.of(2024, 12, 1)
            );
        });
    }

    @Test
    void testItemStatus_Transitions_Valid() {
        Item item = new Item();
        item.setStatus(ItemStatus.AVAILABLE);

        item.setStatus(ItemStatus.INACTIVE);
        assertEquals(ItemStatus.INACTIVE, item.getStatus());

        item.setStatus(ItemStatus.AVAILABLE);
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
    }
}
