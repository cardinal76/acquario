package it.acquario.api.web;

import org.springframework.http.HttpStatus;

/** Un errore da raccontare a chi usa l'app, con lo stato HTTP giusto. */
public class ErroreApi extends RuntimeException {

    private final HttpStatus stato;

    private ErroreApi(HttpStatus stato, String messaggio) {
        super(messaggio);
        this.stato = stato;
    }

    public static ErroreApi nonTrovato(String cosa) {
        return new ErroreApi(HttpStatus.NOT_FOUND, cosa);
    }

    public static ErroreApi nonValido(String messaggio) {
        return new ErroreApi(HttpStatus.BAD_REQUEST, messaggio);
    }

    public static ErroreApi conflitto(String messaggio) {
        return new ErroreApi(HttpStatus.CONFLICT, messaggio);
    }

    public HttpStatus stato() {
        return stato;
    }
}
