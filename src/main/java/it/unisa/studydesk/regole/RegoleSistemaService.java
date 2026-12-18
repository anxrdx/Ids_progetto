package it.unisa.studydesk.regole;

import org.springframework.stereotype.Service;

/**
 * Facade del sottosistema (pattern Facade, ODD): modifica delle regole di sistema (UC_GS_1) e fornitura dei valori correnti agli altri sottosistemi.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Service
public class RegoleSistemaService {

    /** Durata massima di una prenotazione, in ore. Utilizzata da PrenotazioneService. */
    public int getDurataMassima() {
        throw new UnsupportedOperationException("Da implementare (Andrea)");
    }

    /** Tempo massimo per il check-in, in minuti. Utilizzato da PrenotazioneService. */
    public int getTempoCheckIn() {
        throw new UnsupportedOperationException("Da implementare (Andrea)");
    }

    /** Numero di no-show che provoca il blocco. Utilizzato da ScadenzeService. */
    public int getNumeroNoShowBlocco() {
        throw new UnsupportedOperationException("Da implementare (Andrea)");
    }

    /** Durata del blocco, in giorni. Utilizzata da ScadenzeService. */
    public int getDurataBlocco() {
        throw new UnsupportedOperationException("Da implementare (Andrea)");
    }
}
