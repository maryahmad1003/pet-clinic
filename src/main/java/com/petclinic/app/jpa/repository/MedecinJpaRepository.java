package com.petclinic.app.jpa.repository;

import com.petclinic.app.jpa.domain.Medecin;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MedecinJpaRepository extends JpaRepository<Medecin, Long> {
    List<Medecin> findTop5ByNomContainingIgnoreCaseOrPrenomContainingIgnoreCaseOrSpecialiteContainingIgnoreCase(
        String nom,
        String prenom,
        String specialite
    );

    @Query(
        value = """
        select m from Medecin m left join m.clinique c
        where (:query = '' or lower(coalesce(m.nom, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.prenom, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.specialite, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.email, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(c.nom, '')) like lower(concat('%', :query, '%')))
          and (:nom = '' or lower(m.nom) like lower(concat('%', :nom, '%'))
            or lower(m.prenom) like lower(concat('%', :nom, '%')))
          and (:cliniqueId is null or m.clinique.id = :cliniqueId)
          and (:specialite = '' or lower(m.specialite) like lower(concat('%', :specialite, '%')))
        """,
        countQuery = """
        select count(m) from Medecin m left join m.clinique c
        where (:query = '' or lower(coalesce(m.nom, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.prenom, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.specialite, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.email, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(c.nom, '')) like lower(concat('%', :query, '%')))
          and (:nom = '' or lower(m.nom) like lower(concat('%', :nom, '%'))
            or lower(m.prenom) like lower(concat('%', :nom, '%')))
          and (:cliniqueId is null or m.clinique.id = :cliniqueId)
          and (:specialite = '' or lower(m.specialite) like lower(concat('%', :specialite, '%')))
        """
    )
    Page<Medecin> search(
        @Param("nom") String nom,
        @Param("cliniqueId") Long cliniqueId,
        @Param("specialite") String specialite,
        @Param("query") String query,
        Pageable pageable
    );

    @Query(
        """
        select count(m) from Medecin m left join m.clinique c
        where (:query = '' or lower(coalesce(m.nom, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.prenom, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.specialite, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(m.email, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(c.nom, '')) like lower(concat('%', :query, '%')))
          and (:nom = '' or lower(m.nom) like lower(concat('%', :nom, '%'))
            or lower(m.prenom) like lower(concat('%', :nom, '%')))
          and (:cliniqueId is null or m.clinique.id = :cliniqueId)
          and (:specialite = '' or lower(m.specialite) like lower(concat('%', :specialite, '%')))
        """
    )
    long countSearch(
        @Param("nom") String nom,
        @Param("cliniqueId") Long cliniqueId,
        @Param("specialite") String specialite,
        @Param("query") String query
    );
}
