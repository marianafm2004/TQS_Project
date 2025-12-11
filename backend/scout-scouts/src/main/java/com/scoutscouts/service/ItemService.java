package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ItemDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ItemService {

    private final ItemRepository itemRepo;
    private final CategoryRepository categoryRepo;
    private final ItemImageRepository itemImageRepo;
    private final ItemAvailabilityRepository availabilityRepo;
    private final ItemVersionRepository versionRepo;
    private final AuthService authService;

    public ItemService(ItemRepository itemRepo,
                       CategoryRepository categoryRepo,
                       ItemImageRepository itemImageRepo,
                       ItemAvailabilityRepository availabilityRepo,
                       ItemVersionRepository versionRepo,
                       AuthService authService) {
        this.itemRepo = itemRepo;
        this.categoryRepo = categoryRepo;
        this.itemImageRepo = itemImageRepo;
        this.availabilityRepo = availabilityRepo;
        this.versionRepo = versionRepo;
        this.authService = authService;
    }

    public ItemDetails getItem(Long id) {
        Item item = itemRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        List<ItemImage> images = itemImageRepo.findByItemOrderBySortOrderAsc(item);
        List<String> imageUrls = images.stream()
                .map(ItemImage::getImageUrl)
                .collect(Collectors.toList());
        
        List<ItemAvailability> availabilities = availabilityRepo
                .findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        
        List<AvailabilityPeriod> availablePeriods = availabilities.stream()
                .map(ia -> new AvailabilityPeriod(ia.getStartDate(), ia.getEndDate()))
                .collect(Collectors.toList());
        
        return toDetails(item, imageUrls, availablePeriods);
    }

    public List<ItemSummary> listAllVisible() {
        return itemRepo.findByStatus(ItemStatus.AVAILABLE).stream()
                .filter(Item::isVisible)
                .sorted(Comparator.comparing(Item::getCreatedAt).reversed())
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    public List<ItemSummary> listByOwner(Long ownerId) {
        System.out.println("===== LIST BY OWNER =====");
        System.out.println("Owner ID: " + ownerId);
        
        try {
            AppUser owner = authService.getUserOrThrow(ownerId);
            System.out.println("Owner found: " + owner.getFullName());
            System.out.println("Owner role: " + owner.getRole());
            System.out.println("Owner active: " + owner.isActive());
        } catch (Exception e) {
            System.out.println("ERROR getting owner: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
        
        List<Item> items = itemRepo.findByOwnerId(ownerId);
        System.out.println("Items in DB: " + items.size());
        
        // FILTRAR APENAS ITEMS ATIVOS (não INACTIVE)
        return items.stream()
                .filter(item -> item.getStatus() != ItemStatus.INACTIVE)
                .map(this::toSummary)
                .collect(Collectors.toList());
    }
    public List<ItemSummary> getAllItemsForAdmin(Long adminId) {
        AppUser admin = authService.getUserOrThrow(adminId);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Access denied: Admin only");
        }

        // Retorna TODOS os itens (incluindo INACTIVE se existirem)
        // Ordenados por Owner para facilitar a tua visualização "organizada"
        return itemRepo.findAll().stream()
                .sorted(Comparator.comparing((Item i) -> i.getOwner().getFullName())
                        .thenComparing(Item::getCreatedAt).reversed())
                .map(this::toSummary)
                .collect(Collectors.toList());
    }
    public ItemDetails createItem(Long ownerId, ItemRequest req) {
        System.out.println("===== CREATE ITEM SERVICE =====");
        System.out.println("Owner ID: " + ownerId);
        System.out.println("Item name: " + req.name());
        
        // DECLARAR owner FORA DO TRY
        AppUser owner = null;
        
        try {
            owner = authService.getUserOrThrow(ownerId);
            System.out.println("Owner found: " + owner.getFullName());
            System.out.println("Owner role: " + owner.getRole());
            System.out.println("Owner active: " + owner.isActive());
        } catch (Exception e) {
            System.out.println("ERROR getting owner: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }

        // Validate required fields
        if (req.name() == null || req.name().isBlank()) {
            throw new IllegalArgumentException("Item name is required");
        }
        if (req.pricePerDay() == null || req.pricePerDay().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valid price per day is required");
        }
        if (req.imageUrls() == null || req.imageUrls().isEmpty()) {
            throw new IllegalArgumentException("At least one image is required");
        }

        // Get category (optional)
        Category cat = null;
        if (req.categoryId() != null) {
            cat = categoryRepo.findById(req.categoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Category not found"));
        }

        // Create item - AGORA owner ESTÁ DISPONÍVEL AQUI
        Item item = new Item();
        item.setOwner(owner);
        item.setCategory(cat);
        item.setName(req.name());
        item.setDescription(req.description());
        item.setLocation(req.location());
        item.setCondition(req.condition());
        item.setPricePerDay(req.pricePerDay());
        item.setStatus(req.status() == null ? ItemStatus.AVAILABLE : req.status());
        item.setVisible(req.visible() != null ? req.visible() : true);
        
        itemRepo.save(item);

        // resto do código continua igual...
        saveItemVersion(item, "CREATE", ownerId);
        saveImages(item, req.imageUrls());

        if (req.availabilityPeriods() != null && !req.availabilityPeriods().isEmpty()) {
            saveAvailabilityPeriods(item, req.availabilityPeriods());
        } else {
            saveDefaultAvailability(item);
        }

        return getItem(item.getId());
    }

    public ItemDetails updateItem(Long ownerId, Long itemId, ItemRequest req) {
        AppUser owner = authService.getUserOrThrow(ownerId);

        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }

        // Save edit version BEFORE updating
        saveItemVersion(item, "EDIT", ownerId);

        // Update basic fields
        if (req.name() != null && !req.name().isBlank()) {
            item.setName(req.name());
        }
        if (req.description() != null) {
            item.setDescription(req.description());
        }
        if (req.location() != null) {
            item.setLocation(req.location());
        }
        if (req.condition() != null) {
            item.setCondition(req.condition());
        }
        if (req.pricePerDay() != null && req.pricePerDay().compareTo(BigDecimal.ZERO) > 0) {
            item.setPricePerDay(req.pricePerDay());
        }
        if (req.status() != null) {
            item.setStatus(req.status());
        }
        if (req.visible() != null) {
            item.setVisible(req.visible());
        }
        if (req.categoryId() != null) {
            Category cat = categoryRepo.findById(req.categoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Category not found"));
            item.setCategory(cat);
        }

        // Update images if provided
        if (req.imageUrls() != null && !req.imageUrls().isEmpty()) {
            itemImageRepo.deleteByItem(item);
            saveImages(item, req.imageUrls());
        }

        // Update availability if provided
        if (req.availabilityPeriods() != null) {
            availabilityRepo.deleteByItem(item);
            if (!req.availabilityPeriods().isEmpty()) {
                saveAvailabilityPeriods(item, req.availabilityPeriods());
            } else {
                saveDefaultAvailability(item);
            }
        }

        itemRepo.save(item);
        return getItem(item.getId());
    }

    public void deleteItem(Long ownerId, Long itemId) {
        AppUser owner = authService.getUserOrThrow(ownerId);

        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }

        // Save delete version BEFORE soft delete
        saveItemVersion(item, "DELETE", ownerId);

        // Soft delete: set status to INACTIVE
        item.setStatus(ItemStatus.INACTIVE);
        item.setVisible(false); // Also hide from catalog
        itemRepo.save(item);
    }

    public void permanentDeleteItem(Long adminId, Long itemId) {
        AppUser admin = authService.getUserOrThrow(adminId);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Admin only");
        }

        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        // Delete related records first
        availabilityRepo.deleteByItem(item);
        itemImageRepo.deleteByItem(item);
        
        // Delete versions
        versionRepo.deleteByItem(item);
        
        // Finally delete the item
        itemRepo.delete(item);
    }

    public void toggleVisibility(Long ownerId, Long itemId, boolean visible) {
        AppUser owner = authService.getUserOrThrow(ownerId);

        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }

        item.setVisible(visible);
        if (!visible) {
            item.setStatus(ItemStatus.INACTIVE);
        } else {
            item.setStatus(ItemStatus.AVAILABLE);
        }
        
        // Save version for visibility change
        saveItemVersion(item, "VISIBILITY_CHANGE", ownerId);
        
        itemRepo.save(item);
    }

    // REMOVI OS MÉTODOS DE BUSCA - ELES ESTÃO NO SearchServiceInterface
    // getItemsByCategory, getItemsByLocation, getFeaturedItems, getRecentItems

    public List<ItemSummary> getItemsByOwnerAndCategory(Long ownerId, Long categoryId) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        Category category = categoryRepo.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));
        
        return itemRepo.findByOwner(owner).stream()
                .filter(item -> item.getCategory() != null && item.getCategory().getId().equals(categoryId))
                .filter(item -> item.getStatus() != ItemStatus.INACTIVE)
                .sorted(Comparator.comparing(Item::getCreatedAt).reversed())
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    public boolean isItemOwner(Long itemId, Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        return item.getOwner().getId().equals(user.getId());
    }

    public String getItemStatus(Long itemId) {
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        return item.getStatus().name();
    }

    public void updateItemStatus(Long itemId, String status, Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        // Check if user is owner or admin
        boolean isOwner = item.getOwner().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == UserRole.ADMIN;
        
        if (!isOwner && !isAdmin) {
            throw new IllegalStateException("Not authorized to update item status");
        }

        try {
            ItemStatus newStatus = ItemStatus.valueOf(status.toUpperCase());
            item.setStatus(newStatus);
            
            // Save version for status change
            saveItemVersion(item, "STATUS_CHANGE", userId);
            
            itemRepo.save(item);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid status: " + status);
        }
    }

    // --- Helper Methods ---

    private void saveImages(Item item, List<String> imageUrls) {
        for (int i = 0; i < imageUrls.size(); i++) {
            String url = imageUrls.get(i);
            ItemImage img = new ItemImage(item, url, i == 0); // First image is main
            img.setSortOrder(i);
            itemImageRepo.save(img);
        }
    }

    private void saveAvailabilityPeriods(Item item, List<AvailabilityPeriod> periods) {
        for (AvailabilityPeriod period : periods) {
            if (period.startDate() == null || period.endDate() == null) {
                throw new IllegalArgumentException("Invalid date range");
            }
            if (period.endDate().isBefore(period.startDate())) {
                throw new IllegalArgumentException("End date must be after start date");
            }
            
            ItemAvailability availability = new ItemAvailability(
                item, period.startDate(), period.endDate());
            availability.setStatus(AvailabilityStatus.AVAILABLE);
            availabilityRepo.save(availability);
        }
    }

    private void saveDefaultAvailability(Item item) {
        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(90); // Default 90 days availability
        
        ItemAvailability availability = new ItemAvailability(item, start, end);
        availabilityRepo.save(availability);
    }

    private void saveItemVersion(Item item, String changeType, Long changedById) {
        AppUser changedBy = authService.getUserOrThrow(changedById);
        
        ItemVersion version = new ItemVersion();
        version.setItem(item);
        version.setOwner(item.getOwner());
        version.setName(item.getName());
        version.setDescription(item.getDescription());
        version.setLocation(item.getLocation());
        version.setCondition(item.getCondition());
        version.setPricePerDay(item.getPricePerDay());
        version.setStatus(item.getStatus());
        version.setVisible(item.isVisible());
        version.setChangeType(changeType);
        version.setChangedBy(changedBy);
        
        versionRepo.save(version);
    }

    // --- Mapping helpers ---

    private ItemSummary toSummary(Item item) {
        // Get main image
        String mainImageUrl = null;
        List<ItemImage> mainImages = itemImageRepo.findByItemAndIsMain(item, true);
        if (!mainImages.isEmpty()) {
            mainImageUrl = mainImages.get(0).getImageUrl();
        }
        
        // Check availability
        boolean isAvailable = availabilityRepo
                .findByItemAndStatus(item, AvailabilityStatus.AVAILABLE)
                .stream()
                .anyMatch(ia -> !ia.getEndDate().isBefore(LocalDate.now()));
        
        return new ItemSummary(
                item.getId(),
                item.getName(),
                item.getCategory() != null ? item.getCategory().getName() : null,
                item.getOwner().getFullName(),
                item.getLocation(),
                item.getPricePerDay(),
                item.getAvgRating() != null ? item.getAvgRating().doubleValue() : 0.0,
                item.getRatingCount(),
                item.getStatus(),
                mainImageUrl,
                isAvailable
        );
    }

    private ItemDetails toDetails(Item item, List<String> imageUrls, 
                                 List<AvailabilityPeriod> availablePeriods) {
        return new ItemDetails(
            item.getId(),
            item.getName(),
            item.getDescription(),
            item.getLocation(),
            item.getCondition(),
            item.getCategory() != null ? item.getCategory().getName() : null,
            item.getOwner().getId(),
            item.getOwner().getFullName(),
            item.getPricePerDay(),
            item.getAvgRating() != null ? item.getAvgRating().doubleValue() : 0.0,
            item.getRatingCount(),
            item.getTotalRentals(),
            item.getStatus(),
            item.isVisible(),
            imageUrls,
            availablePeriods
        );
    }
}