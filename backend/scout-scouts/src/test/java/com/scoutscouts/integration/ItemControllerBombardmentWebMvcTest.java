// src/test/java/com/scoutscouts/integration/ItemControllerBombardmentWebMvcTest.java
package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.ItemStatus;
import com.scoutscouts.service.ItemService;
import com.scoutscouts.service.SearchServiceInterface;
import com.scoutscouts.web.ItemController;
import com.scoutscouts.web.dto.ItemDtos;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import com.scoutscouts.web.dto.ItemDtos.ItemRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 *
 * KAN-16 Add equipment listing
 * KAN-18 Edit or remove equipment listing
 * KAN-19 Browse equipment catalog
 * KAN-21 View equipment details
 */
@WebMvcTest(ItemController.class)
@AutoConfigureMockMvc(addFilters = false) // <<< critical: prevents auth/403/401 errors in MVC slice
@ActiveProfiles("test")
class ItemControllerBombardmentWebMvcTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper om;

    @MockBean private ItemService itemService;
    @MockBean private SearchServiceInterface searchService;

    @Test
    void listAllVisible_shouldReturnOk_andCallSearchWithEmptyFilters() throws Exception {
        // KAN-19
        when(searchService.searchItems(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk());

        verify(searchService).searchItems(argThat(f ->
                f != null &&
                f.categoryId() == null &&
                f.location() == null &&
                f.minPrice() == null &&
                f.maxPrice() == null &&
                f.startDate() == null &&
                f.endDate() == null &&
                f.searchTerm() == null
        ));
        verifyNoInteractions(itemService);
    }

    @Test
    void listMyItems_shouldReturnOk_whenServiceOk() throws Exception {
        // KAN-18
        when(itemService.listByOwner(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/my-items").header("X-User-Id", "1"))
                .andExpect(status().isOk());

        verify(itemService).listByOwner(1L);
    }

    @Test
    void listMyItems_shouldReturn5xx_whenServiceThrows_andControllerWraps() throws Exception {
        // KAN-18
        when(itemService.listByOwner(1L)).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(get("/api/my-items").header("X-User-Id", "1"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    void createMyItem_shouldReturnOk_whenServiceOk() throws Exception {
        // KAN-16
        ItemRequest req = validItemRequest();
        String body = om.writeValueAsString(req);

        ItemDtos.ItemDetails details = dummyDtoInstance(ItemDtos.ItemDetails.class);
        when(itemService.createItem(eq(1L), any(ItemRequest.class))).thenReturn(details);

        mockMvc.perform(post("/api/items")
                        .header("X-User-Id", "1")
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        verify(itemService).createItem(eq(1L), any(ItemRequest.class));
    }

    @Test
    void createMyItem_shouldReturn5xx_whenServiceThrows_andControllerWraps() throws Exception {
        // KAN-16
        ItemRequest req = validItemRequest();
        String body = om.writeValueAsString(req);

        when(itemService.createItem(eq(1L), any(ItemRequest.class))).thenThrow(new RuntimeException("fail"));

        mockMvc.perform(post("/api/items")
                        .header("X-User-Id", "1")
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is5xxServerError());
    }

    private ItemRequest validItemRequest() {
        return new ItemRequest(
                "Tent",
                "desc",
                "Lisbon",
                "Good",
                new BigDecimal("10.00"),
                1L,
                "Tents",
                ItemStatus.AVAILABLE,
                true,
                List.of("img.jpg"),
                List.of(new AvailabilityPeriod(LocalDate.now().plusDays(1), LocalDate.now().plusDays(2)))
        );
    }

    @SuppressWarnings("unchecked")
    private static <T> T dummyDtoInstance(Class<T> dtoClass) {
        try {
            Constructor<?>[] ctors = dtoClass.getDeclaredConstructors();
            Arrays.sort(ctors, (a, b) -> Integer.compare(b.getParameterCount(), a.getParameterCount()));
            for (Constructor<?> c : ctors) {
                c.setAccessible(true);
                Object[] args = new Object[c.getParameterCount()];
                Class<?>[] pts = c.getParameterTypes();

                for (int i = 0; i < pts.length; i++) {
                    Class<?> t = pts[i];
                    if (t.equals(Long.class) || t.equals(long.class)) args[i] = 123L;
                    else if (t.equals(String.class)) args[i] = "x";
                    else if (t.equals(boolean.class) || t.equals(Boolean.class)) args[i] = true;
                    else if (t.equals(int.class) || t.equals(Integer.class)) args[i] = 1;
                    else if (t.equals(double.class) || t.equals(Double.class)) args[i] = 4.2;
                    else if (t.equals(BigDecimal.class)) args[i] = BigDecimal.TEN;
                    else if (t.equals(LocalDate.class)) args[i] = LocalDate.now().plusDays(1);
                    else if (t.equals(Instant.class)) args[i] = Instant.now();
                    else if (t.isEnum()) args[i] = t.getEnumConstants()[0];
                    else if (List.class.isAssignableFrom(t)) args[i] = List.of();
                    else args[i] = null;
                }
                return (T) c.newInstance(args);
            }
        } catch (Throwable e) {
            throw new AssertionError("Could not instantiate " + dtoClass.getSimpleName(), e);
        }
        throw new AssertionError("No constructors for " + dtoClass.getSimpleName());
    }
}
