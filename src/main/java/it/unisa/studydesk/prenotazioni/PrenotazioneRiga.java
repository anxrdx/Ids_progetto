package it.unisa.studydesk.prenotazioni;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import it.unisa.studydesk.model.StatoPrenotazione;

/**
 * Una prenotazione come appare nella pagina Le mie prenotazioni (MU_5).
 *
 * @param idPrenotazione        identificativo, inviato dai pulsanti "Disdici" e "Sono arrivato"
 * @param nomeAula              nome dell'aula
 * @param edificio              edificio dell'aula
 * @param piano                 piano dell'aula
 * @param numeroPostazione      numero della postazione
 * @param data                  data della prenotazione
 * @param oraInizio             ora di inizio
 * @param oraFine               ora di fine
 * @param stato                 stato attuale ("In attesa di check-in", "Confermata", ...)
 * @param disdicibile           vero se lo studente può ancora disdirla (RF_GP_3)
 * @param checkInAperto         vero se adesso si può fare il check-in con "Sono arrivato" (RF_GP_4)
 * @param minutiRimastiCheckIn  minuti che restano per il check-in (significativo solo se checkInAperto)
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
public record PrenotazioneRiga(
        Integer idPrenotazione,
        String nomeAula,
        String edificio,
        String piano,
        int numeroPostazione,
        LocalDate data,
        LocalTime oraInizio,
        LocalTime oraFine,
        StatoPrenotazione stato,
        boolean disdicibile,
        boolean checkInAperto,
        long minutiRimastiCheckIn) {

    /** Stato da mostrare, es. "In attesa di check-in". */
    public String statoTesto() {
        return stato.getValore();
    }

    /** Classe CSS dell'etichetta colorata dello stato. */
    public String classeStato() {
        return switch (stato) {
            case IN_ATTESA_DI_CHECK_IN -> "etichetta-attesa";
            case CONFERMATA -> "etichetta-confermata";
            case SCADUTA -> "etichetta-scaduta";
            case ANNULLATA -> "etichetta-annullata";
        };
    }

    /** Numero della postazione a due cifre, es. "Postazione 09". */
    public String postazioneTesto() {
        return "Postazione " + String.format("%02d", numeroPostazione);
    }

    /** Durata della fascia, es. "4 ore" o "1 ora e 30 minuti". */
    public String durataTesto() {
        long minuti = Duration.between(oraInizio, oraFine).toMinutes();
        long ore = minuti / 60;
        long resto = minuti % 60;

        String testo = "";
        if (ore > 0) {
            testo = (ore == 1) ? "1 ora" : ore + " ore";
        }
        if (resto > 0) {
            testo = testo.isEmpty() ? resto + " minuti" : testo + " e " + resto + " minuti";
        }
        return testo;
    }
}
