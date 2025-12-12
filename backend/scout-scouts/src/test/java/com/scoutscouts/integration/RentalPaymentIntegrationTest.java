package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RentalPaymentIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AppUserRepository userRepo;
    @Autowired private ItemRepository itemRepo;
    @Autowired private RentalRepository rentalRepo;

    @MockBean private PaymentService paymentService; 

    private AppUser renter;
    private Item item;

    @BeforeEach
    void setUp() {
        rentalRepo.deleteAll();
        itemRepo.deleteAll();
        userRepo.deleteAll();

        AppUser owner = new AppUser();
        owner.setFullName("Owner"); owner.setEmail("o@pay.com"); owner.setPasswordHash("x"); owner.setRole(UserRole.OWNER);
        userRepo.save(owner);

        renter = new AppUser();
        renter.setFullName("Renter"); renter.setEmail("r@pay.com"); renter.setPasswordHash("x"); renter.setRole(UserRole.RENTER);
        renter = userRepo.save(renter);

        item = new Item();
        item.setName("Item Pago"); item.setPricePerDay(BigDecimal.TEN); item.setOwner(owner);
        item = itemRepo.save(item);
    }

    @Test
    void createRental_ShouldSucceed_WhenPaymentApproved() throws Exception {
        when(paymentService.processPayment(any(), any(), any(), any())).thenReturn(true);

        com.scoutscouts.web.dto.RentalDtos.RentalRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalRequest(
                item.getId(), LocalDate.now().plusDays(1), LocalDate.now().plusDays(2), 
                "Notes", "1234567812345678", "12/30", "123"
            );

        mockMvc.perform(post("/api/rentals")
                .header("X-User-Id", renter.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());
    }

    @Test
    void createRental_ShouldFail_WhenPaymentDeclined() throws Exception {
        // Simular o serviço a lançar a exceção que o teu código já lança
        when(paymentService.processPayment(any(), any(), any(), any()))
            .thenThrow(new IllegalArgumentException("Invalid payment details"));

        com.scoutscouts.web.dto.RentalDtos.RentalRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalRequest(
                item.getId(), LocalDate.now().plusDays(1), LocalDate.now().plusDays(2), 
                "Notes", "", "", "" // Dados vazios
            );

        mockMvc.perform(post("/api/rentals")
                .header("X-User-Id", renter.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isConflict()); 
    }
}