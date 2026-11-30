package fr.acturisk.risque;

import fr.acturisk.risque.dto.ParametreRisqueDto;
import fr.acturisk.risque.modele.ParametreRisque;
import fr.acturisk.risque.repository.ParametreRisqueRepository;
import fr.acturisk.risque.service.ParametreRisqueExistantException;
import fr.acturisk.risque.service.ParametreRisqueService;
import fr.acturisk.risque.service.RessourceIntrouvableException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ParametreRisqueServiceTest {
    private final ParametreRisqueRepository parametres = mock(ParametreRisqueRepository.class);
    private final ParametreRisqueService service = new ParametreRisqueService(parametres);
    private final ParametreRisqueDto.Creation demande = new ParametreRisqueDto.Creation("AGE_ELEVE", 0.75, 60.0, true);

    @Test
    void creeUnParametreDeRisque() {
        when(parametres.saveAndFlush(any(ParametreRisque.class))).thenAnswer(appel -> appel.getArgument(0));

        var resultat = service.creer(demande);

        assertThat(resultat.facteur()).isEqualTo("AGE_ELEVE");
        assertThat(resultat.actif()).isTrue();
    }

    @Test
    void refuseUnFacteurExistant() {
        when(parametres.existsByFacteur("AGE_ELEVE")).thenReturn(true);

        assertThatThrownBy(() -> service.creer(demande)).isInstanceOf(ParametreRisqueExistantException.class);
        verify(parametres, never()).saveAndFlush(any());
    }

    @Test
    void traduitLeConflitSiUneAutreRequeteInsereLeFacteur() {
        when(parametres.existsByFacteur("AGE_ELEVE")).thenReturn(false, true);
        when(parametres.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("Contrainte unique"));

        assertThatThrownBy(() -> service.creer(demande)).isInstanceOf(ParametreRisqueExistantException.class);
    }

    @Test
    void desactiveLogiquementUnParametreLorsDeLaSuppression() {
        var parametre = new ParametreRisque("AGE_ELEVE", 0.75, 60.0, true);
        when(parametres.findById(1L)).thenReturn(Optional.of(parametre));

        service.supprimer(1L);

        assertThat(parametre.isActif()).isFalse();
        verify(parametres, never()).delete(any());
        verify(parametres, never()).deleteById(any());
    }

    @Test
    void signaleUnParametreIntrouvable() {
        assertThatThrownBy(() -> service.consulter(99L)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.supprimer(99L)).isInstanceOf(RessourceIntrouvableException.class);
    }
}
