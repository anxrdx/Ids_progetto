package it.unisa.studydesk.regole;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.RegoleSistemaDAO;
import it.unisa.studydesk.model.RegoleSistema;

/**
 * Facade del sottosistema (pattern Facade, ODD): modifica delle regole di sistema (UC_GS_1) e fornitura dei valori correnti agli altri sottosistemi.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Service
public class RegoleSistemaService {

    private final RegoleSistemaDAO regoleSistemaDAO;

    public RegoleSistemaService(RegoleSistemaDAO regoleSistemaDAO) {
        this.regoleSistemaDAO = regoleSistemaDAO;
    }

    /** Durata massima di una prenotazione, in ore. Utilizzata da PrenotazioneService. */
    @Transactional(readOnly = true)
    public int getDurataMassima() {
        return leggiRegole().getDurataMassima();
    }

    /** Tempo massimo per il check-in, in minuti. Utilizzato da PrenotazioneService. */
    @Transactional(readOnly = true)
    public int getTempoCheckIn() {
        return leggiRegole().getTempoCheckIn();
    }

    /** Numero di no-show che provoca il blocco. Utilizzato da ScadenzeService. */
    @Transactional(readOnly = true)
    public int getNumeroNoShowBlocco() {
        return leggiRegole().getNumeroNoShowBlocco();
    }

    /** Durata del blocco, in giorni. Utilizzata da ScadenzeService. */
    @Transactional(readOnly = true)
    public int getDurataBlocco() {
        return leggiRegole().getDurataBlocco();
    }

    /** Legge l'unica riga delle regole (id_regole = 1), inserita da studydesk_init.sql (RNF_OP_1). */
    private RegoleSistema leggiRegole() {
        return regoleSistemaDAO.findById(RegoleSistema.ID_UNICO)
                .orElseThrow(() -> new IllegalStateException("Regole di sistema non inizializzate"));
    }
}