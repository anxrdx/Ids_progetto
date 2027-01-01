package it.unisa.studydesk.aule;

/**
 * Lanciata da AulaService quando i dati di un'aula inseriti in MU_6 non sono validi
 * o quando un'aula non può essere modificata o eliminata (RF_GA_1).
 * Contiene il campo da evidenziare e il messaggio da mostrare al Gestore (RNF_U_3).
 *
 * <p>Proprietaria: Giulia Nazzecone. RF_GA_1: Andrea Zottoli.</p>
 */
public class AulaNonValidaException extends RuntimeException {

    /** Nome del campo del form con l'errore; null se l'errore non riguarda un solo campo. */
    private final String campo;

    public AulaNonValidaException(String campo, String messaggio) {
        super(messaggio);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}