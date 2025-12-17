// src/test/java/com/scoutscouts/integration/AdminCodeJpaIntegrationTest.java
package com.scoutscouts.integration;

import com.scoutscouts.model.AdminCode;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * EPIC 1 - User Management and Identity (Week 1)
 *
 * KAN-9 User account creation
 *
 * Focus: JPA lifecycle + entity defaults.
 */
@DataJpaTest
@ActiveProfiles("test")
class AdminCodeJpaIntegrationTest {

    @PersistenceContext
    private EntityManager em;

    @Test
    void prePersist_shouldSetCreatedAt_whenNull_andDefaultActiveTrue() {
        // KAN-9
        AdminCode code = new AdminCode();
        code.setCodeHash("hash-1");

        assertThat(code.isActive()).isTrue();
        assertThat(code.getCreatedAt()).isNull();

        em.persist(code);
        em.flush();
        em.clear();

        AdminCode reloaded = em.find(AdminCode.class, code.getId());
        assertThat(reloaded).isNotNull();
        assertThat(reloaded.getCodeHash()).isEqualTo("hash-1");
        assertThat(reloaded.isActive()).isTrue();
        assertThat(reloaded.getCreatedAt()).isNotNull();
    }

    @Test
    void prePersist_shouldNotOverrideCreatedAt_whenAlreadySet() {
        // KAN-9
        Instant past = Instant.parse("2020-01-01T00:00:00Z");

        AdminCode code = new AdminCode();
        code.setCodeHash("hash-2");
        code.setActive(false);
        code.setCreatedAt(past);

        em.persist(code);
        em.flush();
        em.clear();

        AdminCode reloaded = em.find(AdminCode.class, code.getId());
        assertThat(reloaded).isNotNull();
        assertThat(reloaded.isActive()).isFalse();
        assertThat(reloaded.getCreatedAt()).isEqualTo(past);
    }
}
