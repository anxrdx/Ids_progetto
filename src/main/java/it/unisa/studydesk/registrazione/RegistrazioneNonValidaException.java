package it.unisa.studydesk.registrazione;

/**
 * Lanciata da RegistrazioneService quando i dati del form MU_2 non sono validi (RF_GS_1).
 * Contiene il campo da evidenziare e il messaggio da mostrare all'ospite (RNF_U_3).
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
public class RegistrazioneNonValidaException extends RuntimeException {

    /** Nome del campo del form con l'errore. */
    private final String campo;

    public RegistrazioneNonValidaException(String campo, String messaggio) {
        super(messaggio);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}