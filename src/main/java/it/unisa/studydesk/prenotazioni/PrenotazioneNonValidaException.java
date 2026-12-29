package it.unisa.studydesk.prenotazioni;

/**
 * Lanciata da una verifica quando la richiesta non è valida.
 * Il messaggio è quello che il Controller mostra allo studente.
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
public class PrenotazioneNonValidaException extends RuntimeException {

    public PrenotazioneNonValidaException(String messaggio) {
        super(messaggio);
    }
}
