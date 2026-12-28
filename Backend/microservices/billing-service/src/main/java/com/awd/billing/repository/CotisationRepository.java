package com.awd.billing.repository;

import com.awd.billing.entity.Cotisation;
import com.awd.billing.entity.StatutCotisation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface CotisationRepository extends JpaRepository<Cotisation, Long> {

    boolean existsByIdContratAndPeriode(Long idContrat, YearMonth periode);

    List<Cotisation> findByIdContratAndStatut(Long idContrat, StatutCotisation statut);

    List<Cotisation> findByStatutAndDateEcheanceBefore(StatutCotisation statut, LocalDate date);

    @Query("""
           select c from Cotisation c
           where (:idContrat is null or c.idContrat = :idContrat)
             and (:idAssure is null or c.idAssure = :idAssure)
             and (:statut is null or c.statut = :statut)
           order by c.dateEcheance
           """)
    List<Cotisation> search(@Param("idContrat") Long idContrat,
                            @Param("idAssure") String idAssure,
                            @Param("statut") StatutCotisation statut);
}
