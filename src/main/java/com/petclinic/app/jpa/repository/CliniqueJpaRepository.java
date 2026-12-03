package com.petclinic.app.jpa.repository;

import com.petclinic.app.jpa.domain.Clinique;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CliniqueJpaRepository extends JpaRepository<Clinique, Long> {
    List<Clinique> findTop5ByNomContainingIgnoreCase(String nom);

    Page<Clinique> findByNomContainingIgnoreCase(String nom, Pageable pageable);

    long countByNomContainingIgnoreCase(String nom);

    @Query(
        "select c from Clinique c where lower(coalesce(c.nom, '')) like lower(concat('%', :query, '%')) or lower(coalesce(c.adresse, '')) like lower(concat('%', :query, '%')) or lower(coalesce(c.telephone, '')) like lower(concat('%', :query, '%'))"
    )
    Page<Clinique> search(@Param("query") String query, Pageable pageable);

    @Query(
        "select count(c) from Clinique c where lower(coalesce(c.nom, '')) like lower(concat('%', :query, '%')) or lower(coalesce(c.adresse, '')) like lower(concat('%', :query, '%')) or lower(coalesce(c.telephone, '')) like lower(concat('%', :query, '%'))"
    )
    long countSearch(@Param("query") String query);
}
