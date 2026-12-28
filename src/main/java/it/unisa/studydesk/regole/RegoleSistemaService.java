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

    /** Un parametro del form MU_9: nome del campo, etichetta mostrata e limiti (UC_GS_1, passo 4). */
    private record Parametro(String campo, String etichetta, int minimo, int massimo) {
    }

    private static final Parametro DURATA_MASSIMA =
            new Parametro("durataMassima", "Durata massima prenotazione", 1, 12);
    private static final Parametro TEMPO_CHECK_IN =
            new Parametro("tempoCheckIn", "Tempo massimo per il check-in", 5, 60);
    private static final Parametro NUMERO_NO_SHOW =
            new Parametro("numeroNoShowBlocco", "Numero di no-show prima del blocco", 1, 10);
    private static final Parametro DURATA_BLOCCO =
            new Parametro("durataBlocco", "Durata del blocco", 1, 30);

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

    /** Valori attuali delle regole, mostrati nel form MU_9 (UC_GS_1, passo 2). */
    @Transactional(readOnly = true)
    public RegoleSistema getRegole() {
        return leggiRegole();
    }

    /**
     * Modifica delle regole di sistema (UC_GS_1, passi 4 e 5).
     *
     * <p>I valori arrivano come testo dal form, così che anche un valore non intero (es. "3,5")
     * venga segnalato. I campi sono controllati nell'ordine del form, come nel Category Partition
     * del Test Plan: per ciascuno si verifica che sia compilato (4.a), che sia un numero intero (4.b)
     * e che rientri nei limiti (4.c). Infine si verifica che almeno un valore sia cambiato (4.d).
     * Al primo errore viene lanciata RegoleNonValideException e le regole restano invariate.</p>
     *
     * <p>I nuovi valori si applicano alle nuove prenotazioni: quelle esistenti hanno già il proprio
     * termine per il check-in, calcolato alla creazione (UC_GS_1, Note).</p>
     */
    @Transactional
    public void modificaRegole(String durataMassima, String tempoCheckIn,
                               String numeroNoShowBlocco, String durataBlocco) {

        int nuovaDurataMassima = verificaValore(DURATA_MASSIMA, durataMassima);
        int nuovoTempoCheckIn = verificaValore(TEMPO_CHECK_IN, tempoCheckIn);
        int nuovoNumeroNoShow = verificaValore(NUMERO_NO_SHOW, numeroNoShowBlocco);
        int nuovaDurataBlocco = verificaValore(DURATA_BLOCCO, durataBlocco);

        RegoleSistema regole = leggiRegole();

        boolean nessunaModifica = regole.getDurataMassima() == nuovaDurataMassima
                && regole.getTempoCheckIn() == nuovoTempoCheckIn
                && regole.getNumeroNoShowBlocco() == nuovoNumeroNoShow
                && regole.getDurataBlocco() == nuovaDurataBlocco;
        if (nessunaModifica) {
            throw new RegoleNonValideException(null, "Non ci sono modifiche da salvare.");
        }

        regole.setDurataMassima(nuovaDurataMassima);
        regole.setTempoCheckIn(nuovoTempoCheckIn);
        regole.setNumeroNoShowBlocco(nuovoNumeroNoShow);
        regole.setDurataBlocco(nuovaDurataBlocco);
        regoleSistemaDAO.save(regole);
    }

    /** Verifica un singolo valore del form e lo restituisce come numero intero. */
    private int verificaValore(Parametro parametro, String valore) {
        // 4.a: campo non compilato
        if (valore == null || valore.isBlank()) {
            throw new RegoleNonValideException(parametro.campo(),
                    "Il campo “" + parametro.etichetta() + "” non è compilato.");
        }

        // 4.b: valore non intero (es. "3,5" o "abc")
        String testo = valore.trim();
        if (!testo.matches("-?\\d+")) {
            throw new RegoleNonValideException(parametro.campo(),
                    "Il valore del campo “" + parametro.etichetta() + "” non è un numero intero.");
        }

        // 4.c: valore fuori dai limiti (un numero con troppe cifre è comunque fuori dai limiti)
        boolean troppeCifre = testo.replace("-", "").length() > 9;
        int numero = troppeCifre ? Integer.MAX_VALUE : Integer.parseInt(testo);
        if (troppeCifre || numero < parametro.minimo() || numero > parametro.massimo()) {
            throw new RegoleNonValideException(parametro.campo(),
                    "Il valore del campo “" + parametro.etichetta() + "” è fuori dai limiti: deve essere compreso tra "
                            + parametro.minimo() + " e " + parametro.massimo() + ".");
        }
        return numero;
    }

    /** Legge l'unica riga delle regole (id_regole = 1), inserita da studydesk_init.sql (RNF_OP_1). */
    private RegoleSistema leggiRegole() {
        return regoleSistemaDAO.findById(RegoleSistema.ID_UNICO)
                .orElseThrow(() -> new IllegalStateException("Regole di sistema non inizializzate"));
    }
}