package it.unisa.studydesk.utenti;

/**
 * Lanciata da UtenteService quando un'operazione della Gestione utenti non è possibile (RF_GS_3),
 * per esempio lo sblocco di uno studente non bloccato o dati non validi per un nuovo Gestore.
 * Contiene l'eventuale campo da evidenziare e il messaggio da mostrare (RNF_U_3).
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
public class OperazioneUtenteNonValidaException extends RuntimeException {

    /** Nome del campo del form con l'errore; null se l'errore non riguarda un campo. */
    private final String campo;

    public OperazioneUtenteNonValidaException(String campo, String messaggio) {
        super(messaggio);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}