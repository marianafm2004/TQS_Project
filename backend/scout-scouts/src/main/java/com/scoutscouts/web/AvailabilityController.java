package com.scoutscouts.web;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/items/{itemId}/availability")
@CrossOrigin(origins = "*")
public class AvailabilityController {

    private final ItemRepository itemRepo;
    private final ItemAvailabilityRepository availabilityRepo;
    private final RentalRepository rentalRepo;
    private final AuthService authService;

    private static final String ITEM_NOT_FOUND = "Item not found";

    public AvailabilityController(ItemRepository itemRepo,
                                 ItemAvailabilityRepository availabilityRepo,
                                 RentalRepository rentalRepo,
                                 AuthService authService) {
        this.itemRepo = itemRepo;
        this.availabilityRepo = availabilityRepo;
        this.rentalRepo = rentalRepo;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAvailability(@PathVariable Long itemId) {
        Item item = itemRepo.findById(itemId).orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));
        List<ItemAvailability> availabilities = availabilityRepo.findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        
        return ResponseEntity.ok(availabilities.stream().map(ia -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", ia.getId());
            map.put("startDate", ia.getStartDate());
            map.put("endDate", ia.getEndDate());
            return map;
        }).toList());
    }

    // --- ADICIONAR (Merge Inteligente) ---
    @PostMapping
    public ResponseEntity<Void> addAvailability(
            @PathVariable Long itemId,
            @RequestBody List<AvailabilityPeriod> periods,
            @RequestHeader("X-User-Id") Long userId) {
        
        Item item = itemRepo.findById(itemId).orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));
        AppUser owner = authService.getUserOrThrow(userId);
        if (!item.getOwner().getId().equals(owner.getId())) throw new IllegalStateException("Not your item");
        
        // 1. Obter períodos existentes
        List<ItemAvailability> existing = availabilityRepo.findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        List<LocalDate[]> allPeriods = existing.stream()
                .map(a -> new LocalDate[]{a.getStartDate(), a.getEndDate()})
                .collect(Collectors.toList());
        
        // 2. Juntar os novos
        for (AvailabilityPeriod p : periods) {
            allPeriods.add(new LocalDate[]{p.startDate(), p.endDate()});
        }
        
        // 3. Fundir tudo e salvar
        List<LocalDate[]> merged = mergeOverlappingPeriods(allPeriods);
        availabilityRepo.deleteAll(existing);
        
        for (LocalDate[] range : merged) {
            ItemAvailability ia = new ItemAvailability(item, range[0], range[1]);
            ia.setStatus(AvailabilityStatus.AVAILABLE);
            availabilityRepo.save(ia);
        }
        
        return ResponseEntity.ok().build();
    }

    // --- REMOVER (Corte Inteligente + Segurança) ---
    @DeleteMapping("/dates")
    public ResponseEntity<Object> removeDates(
            @PathVariable Long itemId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestHeader("X-User-Id") Long userId) {
        
        Item item = itemRepo.findById(itemId).orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));
        if (!item.getOwner().getId().equals(userId)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        
        // 1. SEGURANÇA: Verificar se há alugueres no intervalo a remover
        // (Impede o "contra-ataque" de remover datas vendidas)
        List<Rental> conflicts = rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                item, endDate, startDate);
        
        boolean hasActiveRental = conflicts.stream()
                .anyMatch(r -> r.getStatus() == RentalStatus.CONFIRMED || 
                               r.getStatus() == RentalStatus.ACTIVE || 
                               r.getStatus() == RentalStatus.READY_FOR_PICKUP);
        
        if (hasActiveRental) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Cannot remove dates: Active rentals exist in this period."));
        }
        
        // 2. LÓGICA DE CORTE (Backend faz o trabalho duro)
        List<ItemAvailability> existing = availabilityRepo.findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        List<LocalDate[]> newPeriods = new ArrayList<>();
        
        for (ItemAvailability avail : existing) {
            LocalDate start = avail.getStartDate();
            LocalDate end = avail.getEndDate();
            
            // Se não toca na remoção, mantém
            if (end.isBefore(startDate) || start.isAfter(endDate)) {
                newPeriods.add(new LocalDate[]{start, end});
                continue;
            }
            
            // Se toca, divide:
            // Parte antes
            if (start.isBefore(startDate)) {
                newPeriods.add(new LocalDate[]{start, startDate.minusDays(1)});
            }
            // Parte depois
            if (end.isAfter(endDate)) {
                newPeriods.add(new LocalDate[]{endDate.plusDays(1), end});
            }
        }
        
        // 3. Salvar o resultado
        availabilityRepo.deleteAll(existing);
        for (LocalDate[] range : newPeriods) {
            ItemAvailability ia = new ItemAvailability(item, range[0], range[1]);
            ia.setStatus(AvailabilityStatus.AVAILABLE);
            availabilityRepo.save(ia);
        }
        
        return ResponseEntity.noContent().build();
    }

    // Helper
    private List<LocalDate[]> mergeOverlappingPeriods(List<LocalDate[]> periods) {
        if (periods.isEmpty()) return periods;
        periods.sort(Comparator.comparing(p -> p[0]));
        List<LocalDate[]> merged = new ArrayList<>();
        LocalDate[] current = periods.get(0);
        for (int i = 1; i < periods.size(); i++) {
            LocalDate[] next = periods.get(i);
            if (!next[0].isAfter(current[1].plusDays(1))) {
                if (next[1].isAfter(current[1])) current[1] = next[1];
            } else {
                merged.add(current);
                current = next;
            }
        }
        merged.add(current);
        return merged;
    }
}