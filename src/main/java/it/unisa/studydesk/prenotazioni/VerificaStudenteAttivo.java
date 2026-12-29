package it.unisa.studydesk.prenotazioni;

import java.time.format.DateTimeFormatter;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;

/**
 * ConcreteStrategy (ODD): lo studente si trova nello stato "Attivo" e non è bloccato
 * (UC_GP_1, entry condition; RF_GP_4). È la prima verifica eseguita.
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Component
@Order(1)
public class VerificaStudenteAttivo implements VerificaPrenotazione {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'alle' HH:mm");

    @Override
    public void verifica(RichiestaPrenotazione richiesta) {
        Studente studente = richiesta.studente();

        if (studente.getStato() == StatoUtente.ATTIVO) {
            return;   // tutto ok: la verifica è superata
        }

        // Studente bloccato per i no-show: si indica quando finisce il blocco
        if (studente.getStato() == StatoUtente.BLOCCATO && studente.getFineBlocco() != null) {
            throw new PrenotazioneNonValidaException(
                    "Il tuo account è bloccato fino al " + studente.getFineBlocco().format(FORMATO)
                            + ": per ora non puoi prenotare.");
        }

        throw new PrenotazioneNonValidaException("Il tuo account non è attivo: non puoi prenotare.");
    }
}
