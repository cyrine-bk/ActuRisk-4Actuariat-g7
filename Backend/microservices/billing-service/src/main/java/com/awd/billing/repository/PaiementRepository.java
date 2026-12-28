package com.awd.billing.repository;

import com.awd.billing.entity.Paiement;
import com.awd.billing.entity.SensPaiement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {

    boolean existsByIdSinistre(Long idSinistre);

    @Query("""
           select p from Paiement p
           where (:idAssure is null or p.idAssure = :idAssure)
             and (:sens is null or p.sens = :sens)
           order by p.datePaiement desc
           """)
    List<Paiement> search(@Param("idAssure") String idAssure, @Param("sens") SensPaiement sens);
}
