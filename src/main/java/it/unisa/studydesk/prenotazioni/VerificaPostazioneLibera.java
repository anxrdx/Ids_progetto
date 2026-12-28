package it.unisa.studydesk.prenotazioni;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.model.StatoPrenotazione;

/**
 * ConcreteStrategy (ODD): la postazione non ha prenotazioni attive sovrapposte
 * alla fascia oraria richiesta (UC_GP_1, flusso 4.a; RNF_A_2).
 *
 * <p>Funziona anche con due studenti che confermano insieme: PrenotazioneService blocca prima
 * la riga della postazione, quindi la seconda conferma aspetta la prima e, quando arriva qui,
 * trova la prenotazione appena salvata (SDD, controllo della concorrenza).</p>
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Component
@Order(5)
public class VerificaPostazioneLibera implements VerificaPrenotazione {

    /** Messaggio del flusso 4.a, usato anche dai test. */
    public static final String MESSAGGIO =
            "La postazione non è più disponibile: è stata appena prenotata da un altro studente. Scegline un'altra.";

    private final PrenotazioneDAO prenotazioneDAO;

    public VerificaPostazioneLibera(PrenotazioneDAO prenotazioneDAO) {
        this.prenotazioneDAO = prenotazioneDAO;
    }

    @Override
    public void verifica(RichiestaPrenotazione richiesta) {
        boolean occupata = prenotazioneDAO.esisteSovrapposizionePostazione(
                richiesta.postazione().getIdPostazione(),
                richiesta.data(),
                richiesta.oraInizio(),
                richiesta.oraFine(),
                StatoPrenotazione.ATTIVE);

        if (occupata) {
            throw new PrenotazioneNonValidaException(MESSAGGIO);
        }
    }
}
