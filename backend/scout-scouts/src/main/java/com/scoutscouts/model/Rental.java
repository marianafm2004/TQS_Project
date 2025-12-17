package com.scoutscouts.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rental")
public class Rental {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    private Item item;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "renter_id")
    private AppUser renter;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RentalStatus status = RentalStatus.PENDING;

    @Column(name = "daily_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyPrice;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    // --- NOVOS CAMPOS PARA CUSTÓDIA DIGITAL ---

    // Fotos do Owner a deixar o item (Drop-off)
    @ElementCollection
    @CollectionTable(name = "rental_handover_proofs", joinColumns = @JoinColumn(name = "rental_id"))
    @Column(name = "image_url")
    private List<String> ownerHandoverProofImages = new ArrayList<>();

    @Column(name = "pickup_instructions", columnDefinition = "text")
    private String pickupInstructions; 

    // Fotos do Renter a devolver (Return)
    @ElementCollection
    @CollectionTable(name = "rental_return_proofs", joinColumns = @JoinColumn(name = "rental_id"))
    @Column(name = "image_url")
    private List<String> renterReturnProofImages = new ArrayList<>();

    @Column(name = "return_notes", columnDefinition = "text")
    private String returnNotes; 

    @Column(name = "renter_confirmed_condition")
    private Boolean renterConfirmedCondition = false; 

    // --- TIMESTAMPS DE HISTÓRICO ---
    @Column(name = "dropped_off_at")
    private Instant droppedOffAt;

    @Column(name = "picked_up_at")
    private Instant pickedUpAt;

    @Column(name = "returned_at")
    private Instant returnedAt;

    // --- ESTES ERAM OS QUE FALTAVAM ---
    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;
    // ---------------------------------

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "cancelled_by_user_id")
    private Long cancelledBy; // Guarda o ID de quem cancelou

    public Rental() {
        // Required by JPA
    }

    @PreUpdate
    public void touch() {
        this.updatedAt = Instant.now();
    }

    // --- GETTERS E SETTERS ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Item getItem() { return item; }
    public void setItem(Item item) { this.item = item; }

    public AppUser getRenter() { return renter; }
    public void setRenter(AppUser renter) { this.renter = renter; }

    public AppUser getOwner() { return owner; }
    public void setOwner(AppUser owner) { this.owner = owner; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public RentalStatus getStatus() { return status; }
    public void setStatus(RentalStatus status) { this.status = status; }

    public BigDecimal getDailyPrice() { return dailyPrice; }
    public void setDailyPrice(BigDecimal dailyPrice) { this.dailyPrice = dailyPrice; }

    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    
    // Getters/Setters de Custódia
    public List<String> getOwnerHandoverProofImages() { return ownerHandoverProofImages; }
    public void setOwnerHandoverProofImages(List<String> list) { this.ownerHandoverProofImages = list; }

    public String getPickupInstructions() { return pickupInstructions; }
    public void setPickupInstructions(String s) { this.pickupInstructions = s; }

    public List<String> getRenterReturnProofImages() { return renterReturnProofImages; }
    public void setRenterReturnProofImages(List<String> list) { this.renterReturnProofImages = list; }

    public String getReturnNotes() { return returnNotes; }
    public void setReturnNotes(String s) { this.returnNotes = s; }

    public Boolean isRenterConfirmedCondition() { return renterConfirmedCondition; }
    public void setRenterConfirmedCondition(Boolean b) { this.renterConfirmedCondition = b; }

    // Getters/Setters de Timestamps
    public Instant getDroppedOffAt() { return droppedOffAt; }
    public void setDroppedOffAt(Instant droppedOffAt) { this.droppedOffAt = droppedOffAt; }

    public Instant getPickedUpAt() { return pickedUpAt; }
    public void setPickedUpAt(Instant pickedUpAt) { this.pickedUpAt = pickedUpAt; }

    public Instant getReturnedAt() { return returnedAt; }
    public void setReturnedAt(Instant returnedAt) { this.returnedAt = returnedAt; }

    // --- GETTERS E SETTERS DOS CAMPOS NOVOS ---
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }

    public Instant getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(Instant cancelledAt) { this.cancelledAt = cancelledAt; }
    // ------------------------------------------

    // Getters/Setters de Sistema
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public Long getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(Long cancelledBy) { this.cancelledBy = cancelledBy; }
}