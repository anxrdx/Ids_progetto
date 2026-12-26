package it.unisa.studydesk.prenotazioni;

import java.time.LocalDate;
import java.time.LocalTime;

import it.unisa.studydesk.model.Postazione;
import it.unisa.studydesk.model.Studente;

/**
 * I dati che lo studente invia quando cerca le aule o prenota una postazione.
 * Le verifiche del pattern Strategy (ODD) controllano un oggetto di questo tipo.
 *
 * <p>Nella ricerca delle aule studente e postazione non ci sono ancora e valgono null:
 * le verifiche usate dalla ricerca (dati e durata massima) leggono solo data e orari.</p>
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
public record RichiestaPrenotazione(
        Studente studente,
        Postazione postazione,
        LocalDate data,
        LocalTime oraInizio,
        LocalTime oraFine) {

    /** Richiesta della ricerca aule: solo data e fascia oraria. */
    public static RichiestaPrenotazione perRicerca(LocalDate data, LocalTime oraInizio, LocalTime oraFine) {
        return new RichiestaPrenotazione(null, null, data, oraInizio, oraFine);
    }
}
