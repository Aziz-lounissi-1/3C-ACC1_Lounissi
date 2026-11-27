package tn.esprit.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Levee quand une entite demandee n'existe pas : renvoie HTTP 404 au lieu d'une
 * NullPointerException (HTTP 500).
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String entity, Long id) {
        super(entity + " introuvable : id=" + id);
    }
}
