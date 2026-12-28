package it.acquario.api.web;

import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** Tutti gli errori nella forma {"errore": "..."}. */
@RestControllerAdvice
public class GestoreErrori {

    @ExceptionHandler(ErroreApi.class)
    ResponseEntity<Map<String, String>> api(ErroreApi errore) {
        return risposta(errore.stato(), errore.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> datiNonValidi(MethodArgumentNotValidException errore) {
        return risposta(
                HttpStatus.BAD_REQUEST,
                errore.getBindingResult().getFieldErrors().stream()
                        .map(campo -> campo.getDefaultMessage())
                        .distinct()
                        .sorted()
                        .collect(Collectors.joining(", ")));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> illeggibile(HttpMessageNotReadableException errore) {
        return risposta(HttpStatus.BAD_REQUEST, "I dati inviati non sono leggibili");
    }

    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<Map<String, String>> doppione(DuplicateKeyException errore) {
        return risposta(HttpStatus.CONFLICT, "Esiste già un pesce con questo nome");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Map<String, String>> troppoGrande(MaxUploadSizeExceededException errore) {
        return risposta(HttpStatus.PAYLOAD_TOO_LARGE, "Il file supera 1 MB");
    }

    private static ResponseEntity<Map<String, String>> risposta(HttpStatus stato, String testo) {
        return ResponseEntity.status(stato).body(Map.of("errore", testo));
    }
}
