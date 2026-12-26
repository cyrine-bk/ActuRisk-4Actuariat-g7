package fr.acturisk.risque.web;

import fr.acturisk.risque.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GestionErreurs {
    @ExceptionHandler({ProfilRisqueExistantException.class, ParametreRisqueExistantException.class})
    ProblemDetail ressourceExistante(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    ProblemDetail ressourceIntrouvable(RessourceIntrouvableException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(DonneesScoringInvalidesException.class)
    ProblemDetail donneesScoringInvalides(DonneesScoringInvalidesException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(ServiceScoringReponseInvalideException.class)
    ProblemDetail scoringReponseInvalide(ServiceScoringReponseInvalideException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, exception.getMessage());
    }

    @ExceptionHandler(ServiceScoringIndisponibleException.class)
    ProblemDetail scoringIndisponible(ServiceScoringIndisponibleException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException exception) {
        var probleme = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Le contenu de la requête est invalide.");
        probleme.setProperty("erreurs", exception.getBindingResult().getFieldErrors().stream()
                .map(erreur -> new ErreurChamp(erreur.getField(), erreur.getDefaultMessage())).toList());
        return probleme;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail corpsInvalide() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Le corps JSON est absent ou mal formé.");
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HandlerMethodValidationException.class})
    ProblemDetail parametreInvalide() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Un paramètre de la requête est invalide.");
    }

    record ErreurChamp(String champ, String message) {}
}
