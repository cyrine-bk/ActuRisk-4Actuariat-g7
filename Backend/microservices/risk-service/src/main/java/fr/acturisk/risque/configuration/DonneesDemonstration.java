package fr.acturisk.risque.configuration;

import fr.acturisk.risque.modele.ParametreRisque;
import fr.acturisk.risque.repository.ParametreRisqueRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConditionalOnProperty(name = "risque.demonstration.active", havingValue = "true")
public class DonneesDemonstration {
    @Bean
    ApplicationRunner initialiserParametres(ParametreRisqueRepository parametres) {
        return args -> {
            var exemples = List.of(
                    new ParametreRisque("TABAGISME", 1.0, 1.0, true),
                    new ParametreRisque("IMC_ELEVE", 0.8, 30.0, true),
                    new ParametreRisque("ACTIVITE_FAIBLE", 0.5, 1.0, true));
            for (var exemple : exemples) {
                if (!parametres.existsByFacteur(exemple.getFacteur())) {
                    parametres.save(exemple);
                }
            }
        };
    }
}
