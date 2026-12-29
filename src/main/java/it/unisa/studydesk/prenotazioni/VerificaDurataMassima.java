package it.unisa.studydesk.prenotazioni;

import java.time.Duration;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import it.unisa.studydesk.regole.RegoleSistemaService;

/**
 * ConcreteStrategy (ODD): la fascia oraria non supera la durata massima
 * stabilita nelle regole di sistema (RF_GP_2).
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Component
@Order(3)
public class VerificaDurataMassima implements VerificaPrenotazione {

    /** La durata massima la decide l'Amministratore: si legge dalle regole di sistema. */
    private final RegoleSistemaService regoleSistemaService;

    public VerificaDurataMassima(RegoleSistemaService regoleSistemaService) {
        this.regoleSistemaService = regoleSistemaService;
    }

    @Override
    public void verifica(RichiestaPrenotazione richiesta) {
        int oreMassime = regoleSistemaService.getDurataMassima();

        // Durata della fascia, es. dalle 09:00 alle 13:00 = 240 minuti
        long minutiRichiesti = Duration.between(richiesta.oraInizio(), richiesta.oraFine()).toMinutes();

        if (minutiRichiesti > oreMassime * 60L) {
            throw new PrenotazioneNonValidaException(
                    "La fascia oraria non può superare " + oreMassime + " ore.");
        }
    }
}
