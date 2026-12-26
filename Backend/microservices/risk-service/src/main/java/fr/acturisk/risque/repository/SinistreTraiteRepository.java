package fr.acturisk.risque.repository;

import fr.acturisk.risque.modele.SinistreTraite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface SinistreTraiteRepository extends JpaRepository<SinistreTraite, Long> {
    int countByIdAssureAndDateIncidentGreaterThanEqual(String idAssure, LocalDate dateDebut);
}
