package com.scoutscouts.unit;

import com.scoutscouts.model.WishlistItemId;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WishlistUnitTest {

    @Test
    void wishlistItemId_EqualsAndHashCode_ShouldWorkCorrectly() {
        // IDs iguais devem ser considerados iguais
        WishlistItemId id1 = new WishlistItemId(1L, 100L);
        WishlistItemId id2 = new WishlistItemId(1L, 100L);
        
        // IDs diferentes
        WishlistItemId id3 = new WishlistItemId(2L, 100L); // Renter diferente
        WishlistItemId id4 = new WishlistItemId(1L, 200L); // Item diferente

        // Testar Equals
        assertEquals(id1, id2, "Mesmos IDs devem ser iguais");
        assertNotEquals(id1, id3, "Renters diferentes devem ser diferentes");
        assertNotEquals(id1, id4, "Itens diferentes devem ser diferentes");

        // Testar HashCode (obrigatório para chaves compostas)
        assertEquals(id1.hashCode(), id2.hashCode(), "HashCodes devem bater certo");
        assertNotEquals(id1.hashCode(), id3.hashCode());
    }
}