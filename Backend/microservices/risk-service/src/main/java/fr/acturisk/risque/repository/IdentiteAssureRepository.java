package fr.acturisk.risque.repository;

import fr.acturisk.risque.modele.IdentiteAssure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface IdentiteAssureRepository extends JpaRepository<IdentiteAssure, String> {
    @Query("""
            select i from IdentiteAssure i where exists
                (select p.id from ProfilRisque p where p.idAssure = i.idAssure)
            """)
    List<IdentiteAssure> avecProfil();
}
