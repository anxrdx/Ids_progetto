package it.unisa.studydesk.prenotazioni;

import java.time.LocalDateTime;
import java.util.List;

/**
 * I dati della pagina Le mie prenotazioni (MU_5, RF_GP_3): le prenotazioni dello studente
 * divise in tre gruppi e il suo contatore di no-show.
 *
 * @param matricola          matricola dello studente, mostrata in alto
 * @param inCorso            la prenotazione in corso adesso, oppure null se non ce n'è una
 * @param prossime           prenotazioni attive che devono ancora iniziare, dalla più vicina
 * @param storico            prenotazioni passate, scadute o annullate, dalla più recente
 * @param numeroNoShow       no-show attuali dello studente
 * @param sogliaNoShow       numero di no-show che fa scattare il blocco (regole di sistema)
 * @param durataBloccoGiorni durata del blocco in giorni (regole di sistema)
 * @param fineBlocco         fine del blocco se lo studente è bloccato, altrimenti null
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
public record LeMiePrenotazioni(
        String matricola,
        PrenotazioneRiga inCorso,
        List<PrenotazioneRiga> prossime,
        List<PrenotazioneRiga> storico,
        int numeroNoShow,
        int sogliaNoShow,
        int durataBloccoGiorni,
        LocalDateTime fineBlocco) {

    /** Vero se lo studente è bloccato: la pagina mostra fino a quando (RF_GP_4). */
    public boolean bloccato() {
        return fineBlocco != null;
    }
}
