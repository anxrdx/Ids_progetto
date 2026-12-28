package it.unisa.studydesk.regole;

/**
 * Lanciata da RegoleSistemaService quando i valori inseriti nel form MU_9 non sono validi
 * (UC_GS_1, flussi alternativi 4.a, 4.b, 4.c e 4.d).
 * Contiene il campo da evidenziare e il messaggio da mostrare all'amministratore (RNF_U_3).
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
public class RegoleNonValideException extends RuntimeException {

    /** Nome del campo del form con l'errore; null se l'errore non riguarda un solo campo (4.d). */
    private final String campo;

    public RegoleNonValideException(String campo, String messaggio) {
        super(messaggio);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}