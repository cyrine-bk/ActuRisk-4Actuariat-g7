package com.awd.policy.repository;

import com.awd.policy.entity.Contrat;
import com.awd.policy.entity.StatutContrat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContratRepository extends JpaRepository<Contrat, Long> {

    /** Liste les contrats, filtres optionnels sur l'assure et le statut. */
    @Query("""
            select c from Contrat c join fetch c.formule
            where (:idAssure is null or c.idAssure = :idAssure)
              and (:statut is null or c.statut = :statut)
            order by c.id
            """)
    List<Contrat> search(@Param("idAssure") String idAssure, @Param("statut") StatutContrat statut);

    boolean existsByFormuleId(Long formuleId);
}
