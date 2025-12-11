package com.scoutscouts.repository;

import com.scoutscouts.model.AdminCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface AdminCodeRepository extends JpaRepository<AdminCode, Long> {
    
    // Usar o nome do campo na Entity (active), não o nome da coluna
    Optional<AdminCode> findFirstByActiveTrue();
    
    // Ou usar @Query se preferires
    @Query("SELECT ac FROM AdminCode ac WHERE ac.active = true")
    Optional<AdminCode> findActiveCode();
}
