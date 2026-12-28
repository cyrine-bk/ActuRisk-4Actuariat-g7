package fr.acturisk.risque;

import fr.acturisk.risque.dto.ProfilRisqueDto;
import fr.acturisk.risque.modele.NiveauActivite;
import fr.acturisk.risque.modele.ProfilRisque;
import fr.acturisk.risque.repository.ProfilRisqueRepository;
import fr.acturisk.risque.service.ProfilRisqueExistantException;
import fr.acturisk.risque.service.ProfilRisqueService;
import fr.acturisk.risque.service.RessourceIntrouvableException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfilRisqueServiceTest {
    private static final String ASSURE = "DEMO-001";
    private final ProfilRisqueRepository profils = mock(ProfilRisqueRepository.class);
    private final ProfilRisqueService service = new ProfilRisqueService(profils, evenement -> {});
    private final ProfilRisqueDto.Creation demande = new ProfilRisqueDto.Creation(
            ASSURE, LocalDate.of(1990, 1, 1), 170, 68.0, false, NiveauActivite.MOYEN);

    @Test
    void renseigneLaDateDeMiseAJourALaCreation() {
        when(profils.saveAndFlush(any(ProfilRisque.class))).thenAnswer(appel -> appel.getArgument(0));

        var resultat = service.creer(demande);

        assertThat(resultat.idAssure()).isEqualTo(ASSURE);
        assertThat(resultat.dateMiseAJour()).isNotNull();
    }

    @Test
    void refuseUnProfilExistant() {
        when(profils.existsByIdAssure(ASSURE)).thenReturn(true);

        assertThatThrownBy(() -> service.creer(demande)).isInstanceOf(ProfilRisqueExistantException.class);
        verify(profils, never()).saveAndFlush(any());
    }

    @Test
    void traduitLeConflitSiUneAutreRequeteInsereLeProfil() {
        when(profils.existsByIdAssure(ASSURE)).thenReturn(false, true);
        when(profils.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("Contrainte unique"));

        assertThatThrownBy(() -> service.creer(demande)).isInstanceOf(ProfilRisqueExistantException.class);
    }

    @Test
    void signaleUnProfilIntrouvable() {
        assertThatThrownBy(() -> service.consulter(ASSURE)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.supprimer(ASSURE)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void listeEtSupprimeUnProfilExistant() {
        var profil = new ProfilRisque(ASSURE);
        profil.actualiser(LocalDate.of(1990, 1, 1), 170, 68.0, false, NiveauActivite.MOYEN);
        when(profils.findAll(any(org.springframework.data.domain.Sort.class))).thenReturn(List.of(profil));
        when(profils.findByIdAssure(ASSURE)).thenReturn(Optional.of(profil));

        assertThat(service.lister()).hasSize(1);

        service.supprimer(ASSURE);
        verify(profils).delete(profil);
    }
}
