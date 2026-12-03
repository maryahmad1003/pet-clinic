package com.petclinic.app.jpa.repository;

import com.petclinic.app.jpa.domain.Clinique;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CliniqueJpaRepository extends JpaRepository<Clinique, Long> {
    List<Clinique> findTop5ByNomContainingIgnoreCase(String nom);

    Page<Clinique> findByNomContainingIgnoreCase(String nom, Pageable pageable);

    long countByNomContainingIgnoreCase(String nom);
}
