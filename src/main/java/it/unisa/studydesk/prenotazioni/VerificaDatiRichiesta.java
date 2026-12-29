package it.unisa.studydesk.prenotazioni;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * ConcreteStrategy (ODD): data, ora di inizio e ora di fine sono compilate,
 * l'inizio non è già passato e l'ora di fine è successiva all'ora di inizio (RF_GP_1).
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Component
@Order(2)
public class VerificaDatiRichiesta implements VerificaPrenotazione {

    /** Orologio iniettato da Spring: nei test è fisso al 16/11/2026 09:00 (TestClockConfig). */
    private final Clock clock;

    public VerificaDatiRichiesta(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void verifica(RichiestaPrenotazione richiesta) {
        // 1. Tutti e tre i campi devono essere compilati
        if (richiesta.data() == null || richiesta.oraInizio() == null || richiesta.oraFine() == null) {
            throw new PrenotazioneNonValidaException("Indica data, ora di inizio e ora di fine.");
        }

        // 2. L'ora di fine deve venire dopo l'ora di inizio
        if (!richiesta.oraFine().isAfter(richiesta.oraInizio())) {
            throw new PrenotazioneNonValidaException("L'ora di fine deve essere successiva all'ora di inizio.");
        }

        // 3. L'inizio della fascia non deve essere già passato
        LocalDateTime inizio = LocalDateTime.of(richiesta.data(), richiesta.oraInizio());
        LocalDateTime adesso = LocalDateTime.now(clock);
        if (inizio.isBefore(adesso)) {
            throw new PrenotazioneNonValidaException("La data e l'ora di inizio non possono essere già passate.");
        }
    }
}
