package com.scoutscouts.model;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class WishlistItemId implements Serializable {

    private Long renterId;
    private Long itemId;

    public WishlistItemId() {
    }

    public WishlistItemId(Long renterId, Long itemId) {
        this.renterId = renterId;
        this.itemId = itemId;
    }

    public Long getRenterId() {
        return renterId;
    }

    public void setRenterId(Long renterId) {
        this.renterId = renterId;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WishlistItemId)) return false;
        WishlistItemId that = (WishlistItemId) o;
        return Objects.equals(renterId, that.renterId) &&
               Objects.equals(itemId, that.itemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(renterId, itemId);
    }
}
