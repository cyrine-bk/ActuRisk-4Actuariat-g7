package fr.acturisk.risque.repository;

import fr.acturisk.risque.modele.ParametreRisque;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametreRisqueRepository extends JpaRepository<ParametreRisque, Long> {
    boolean existsByFacteur(String facteur);
}
