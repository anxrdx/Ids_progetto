package it.unisa.studydesk.prenotazioni;

/**
 * Strategy del pattern Strategy (ODD): una singola verifica sulla richiesta dello studente.
 * Ogni ConcreteStrategy è una classe @Component che implementa questa interfaccia.
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
public interface VerificaPrenotazione {

    /**
     * Controlla la richiesta. Se la richiesta va bene non fa nulla;
     * se non va bene lancia PrenotazioneNonValidaException con il messaggio per lo studente.
     */
    void verifica(RichiestaPrenotazione richiesta);
}
