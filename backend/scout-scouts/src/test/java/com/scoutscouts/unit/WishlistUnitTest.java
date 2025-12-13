package com.scoutscouts.unit;

import com.scoutscouts.model.WishlistItemId;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WishlistUnitTest {

    // EPIC5 -> Wishlist (KAN 125)
    @Test
    void wishlistItemId_EqualsAndHashCode_ShouldWorkCorrectly() {

        WishlistItemId id1 = new WishlistItemId(1L, 100L);
        WishlistItemId id2 = new WishlistItemId(1L, 100L);
        WishlistItemId id3 = new WishlistItemId(2L, 100L); 
        WishlistItemId id4 = new WishlistItemId(1L, 200L); 

        assertEquals(id1, id2, "Mesmos IDs devem ser iguais");
        assertNotEquals(id1, id3, "Renters diferentes devem ser diferentes");
        assertNotEquals(id1, id4, "Itens diferentes devem ser diferentes");

        assertEquals(id1.hashCode(), id2.hashCode(), "HashCodes devem bater certo");
        assertNotEquals(id1.hashCode(), id3.hashCode());
    }
}