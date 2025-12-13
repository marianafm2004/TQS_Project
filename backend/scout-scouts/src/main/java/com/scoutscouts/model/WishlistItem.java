package com.scoutscouts.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "wishlist_item")
public class WishlistItem {

    @EmbeddedId
    private WishlistItemId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("renterId")
    @JoinColumn(name = "renter_id")
    private AppUser renter;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("itemId")
    @JoinColumn(name = "item_id")
    private Item item;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public WishlistItem() {
        // Required by JPA
    }

    public WishlistItemId getId() {
        return id;
    }

    public void setId(WishlistItemId id) {
        this.id = id;
    }

    public AppUser getRenter() {
        return renter;
    }

    public void setRenter(AppUser renter) {
        this.renter = renter;
    }

    public Item getItem() {
        return item;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
