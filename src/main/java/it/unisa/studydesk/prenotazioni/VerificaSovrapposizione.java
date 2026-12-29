package it.unisa.studydesk.prenotazioni;

import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.model.Prenotazione;
import it.unisa.studydesk.model.StatoPrenotazione;

/**
 * ConcreteStrategy (ODD): lo studente non ha altre prenotazioni attive nella stessa
 * fascia oraria (UC_GP_1, flusso 4.b). Se ne ha una, il messaggio la mostra (TC_GP_2).
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Component
@Order(6)
public class VerificaSovrapposizione implements VerificaPrenotazione {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PrenotazioneDAO prenotazioneDAO;

    public VerificaSovrapposizione(PrenotazioneDAO prenotazioneDAO) {
        this.prenotazioneDAO = prenotazioneDAO;
    }

    @Override
    public void verifica(RichiestaPrenotazione richiesta) {
        List<Prenotazione> sovrapposte = prenotazioneDAO.trovaSovrapposteStudente(
                richiesta.studente().getIdUtente(),
                richiesta.data(),
                richiesta.oraInizio(),
                richiesta.oraFine(),
                StatoPrenotazione.ATTIVE);

        if (sovrapposte.isEmpty()) {
            return;   // nessuna sovrapposizione: la verifica è superata
        }

        // Si mostra la prenotazione già esistente, es.
        // "Aula Studio Informatica, Postazione 14, 19/11/2026, 14:00–18:00"
        Prenotazione esistente = sovrapposte.get(0);
        String descrizione = esistente.getPostazione().getAula().getNome()
                + ", Postazione " + String.format("%02d", esistente.getPostazione().getNumero())
                + ", " + esistente.getData().format(FORMATO_DATA)
                + ", " + esistente.getOraInizio() + "–" + esistente.getOraFine();

        throw new PrenotazioneNonValidaException(
                "Hai già una prenotazione nella stessa fascia oraria: " + descrizione + ".");
    }
}
