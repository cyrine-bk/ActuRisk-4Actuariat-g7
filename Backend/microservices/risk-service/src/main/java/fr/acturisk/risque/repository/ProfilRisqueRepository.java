package fr.acturisk.risque.repository;

import fr.acturisk.risque.modele.ProfilRisque;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ProfilRisqueRepository extends JpaRepository<ProfilRisque, Long> {
    Optional<ProfilRisque> findByIdAssure(String idAssure);
    boolean existsByIdAssure(String idAssure);
}
