package com.scoutscouts.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "item_image")
public class ItemImage {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    private Item item;
    
    @Column(name = "image_url", nullable = false, length = 255)
    private String imageUrl;
    
    @Column(name = "is_main", nullable = false)
    private boolean isMain = false;
    
    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    
    // Constructors
    public ItemImage() {}
    
    public ItemImage(Item item, String imageUrl, boolean isMain) {
        this.item = item;
        this.imageUrl = imageUrl;
        this.isMain = isMain;
    }
    
    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Item getItem() { return item; }
    public void setItem(Item item) { this.item = item; }
    
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    
    public boolean isMain() { return isMain; }
    public void setMain(boolean main) { isMain = main; }
    
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}