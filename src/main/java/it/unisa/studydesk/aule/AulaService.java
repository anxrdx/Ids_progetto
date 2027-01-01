package it.unisa.studydesk.aule;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.AulaDAO;
import it.unisa.studydesk.dao.ChiusuraDAO;
import it.unisa.studydesk.dao.PostazioneDAO;
import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.Postazione;

/**
 * Facade del sottosistema (pattern Facade, ODD): aggiunta, modifica, eliminazione e visualizzazione delle aule; informazioni su aule, postazioni e chiusure per gli altri sottosistemi.
 *
 * <p>Proprietaria: Giulia Nazzecone. Aggiunta, modifica ed eliminazione delle aule (RF_GA_1): Andrea Zottoli.</p>
 */
@Service
public class AulaService {

    /** Numero massimo di postazioni di un'aula, per non generare per errore migliaia di righe. */
    static final int MAX_POSTAZIONI = 200;

    private final AulaDAO aulaDAO;
    private final PostazioneDAO postazioneDAO;
    private final ChiusuraDAO chiusuraDAO;
    private final PrenotazioneDAO prenotazioneDAO;
    private final Clock clock;

    public AulaService(AulaDAO aulaDAO, PostazioneDAO postazioneDAO, ChiusuraDAO chiusuraDAO,
                       PrenotazioneDAO prenotazioneDAO, Clock clock) {
        this.aulaDAO = aulaDAO;
        this.postazioneDAO = postazioneDAO;
        this.chiusuraDAO = chiusuraDAO;
        this.prenotazioneDAO = prenotazioneDAO;
        this.clock = clock;
    }

    /**
     * Tutte le aule, in ordine alfabetico.
     * Utilizzata da PrenotazioneService (ricerca delle aule disponibili, MU_3).
     */
    @Transactional(readOnly = true)
    public List<Aula> getAule() {
        return aulaDAO.findAllByOrderByNomeAsc();
    }

    /**
     * L'aula con l'id indicato, se esiste.
     * Utilizzata da PrenotazioneService (piantina dell'aula, MU_4) e dalla modifica di un'aula (MU_6).
     */
    @Transactional(readOnly = true)
    public Optional<Aula> getAula(int idAula) {
        return aulaDAO.findById(idAula);
    }

    /**
     * Le postazioni dell'aula, ordinate per numero.
     * Utilizzata da PrenotazioneService (piantina dell'aula, MU_4).
     */
    @Transactional(readOnly = true)
    public List<Postazione> getPostazioni(int idAula) {
        return postazioneDAO.findByAulaIdAulaOrderByNumeroAsc(idAula);
    }

    /**
     * La postazione con l'id indicato, con la sua riga bloccata fino alla fine della transazione
     * (lock esclusivo, SDD). Va chiamata dentro la transazione di PrenotazioneService.prenota:
     * così due conferme sulla stessa postazione vengono eseguite una dopo l'altra (UC_GP_1, flusso 4.a).
     */
    @Transactional
    public Optional<Postazione> getPostazionePerPrenotazione(int idPostazione) {
        return postazioneDAO.findByIdPerAggiornamento(idPostazione);
    }

    /**
     * Indica se l'aula è chiusa nella data indicata.
     * Utilizzata da PrenotazioneService (ricerca delle aule e VerificaAulaAperta, ODD).
     */
    @Transactional(readOnly = true)
    public boolean isChiusa(int idAula, LocalDate data) {
        return chiusuraDAO.existsByAulaIdAulaAndData(idAula, data);
    }

    // ------------------------------------------------------------------
    // Gestione aule (RF_GA_1, MU_6)
    // ------------------------------------------------------------------

    /**
     * Elenco delle aule per la tabella di MU_6, in ordine alfabetico, con lo stato di oggi:
     * "Chiusa" se per oggi è registrata una chiusura, altrimenti "Aperta" (RF_GA_1).
     */
    @Transactional(readOnly = true)
    public List<AulaGestione> getElencoAule() {
        LocalDate oggi = LocalDate.now(clock);
        List<AulaGestione> elenco = new ArrayList<>();
        for (Aula aula : aulaDAO.findAllByOrderByNomeAsc()) {
            boolean chiusa = chiusuraDAO.existsByAulaIdAulaAndData(aula.getIdAula(), oggi);
            elenco.add(new AulaGestione(aula, chiusa));
        }
        return elenco;
    }

    /**
     * Aggiunge un'aula e, nella stessa transazione, le sue postazioni numerate da 1
     * al numero indicato (SDD, operazione "Aggiunta aula").
     *
     * @throws AulaNonValidaException se un dato non è valido o il nome è già usato
     */
    @Transactional
    public Aula aggiungiAula(String nome, String edificio, String piano,
                             String orarioApertura, String orarioChiusura, String numeroPostazioni) {
        DatiAula dati = verificaDati(nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);

        if (aulaDAO.existsByNome(dati.nome())) {
            throw new AulaNonValidaException("nome", "Esiste già un'aula con questo nome.");
        }

        Aula aula = aulaDAO.save(new Aula(dati.nome(), dati.edificio(), dati.piano(),
                dati.apertura(), dati.chiusura(), dati.postazioni()));
        creaPostazioni(aula, 1, dati.postazioni());
        return aula;
    }

    /**
     * Modifica i dati di un'aula. Se il numero di postazioni aumenta si aggiungono le postazioni
     * mancanti; se diminuisce si eliminano quelle con il numero più alto, ma soltanto se non hanno
     * prenotazioni, perché lo storico deve restare consultabile (SDD, RF_GP_3).
     *
     * @throws AulaNonValidaException se l'aula non esiste, un dato non è valido, il nome è già usato
     *                                da un'altra aula o le postazioni da eliminare hanno prenotazioni
     */
    @Transactional
    public void modificaAula(int idAula, String nome, String edificio, String piano,
                             String orarioApertura, String orarioChiusura, String numeroPostazioni) {
        Aula aula = aulaDAO.findById(idAula)
                .orElseThrow(() -> new AulaNonValidaException(null, "L'aula selezionata non esiste."));

        DatiAula dati = verificaDati(nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);

        if (aulaDAO.existsByNomeAndIdAulaNot(dati.nome(), idAula)) {
            throw new AulaNonValidaException("nome", "Esiste già un'aula con questo nome.");
        }

        int attuali = aula.getNumeroPostazioni();
        int nuove = dati.postazioni();

        if (nuove < attuali) {
            // Riduzione: si eliminano le postazioni da nuove + 1 ad attuali, se non hanno prenotazioni
            if (prenotazioneDAO.existsByPostazioneAulaIdAulaAndPostazioneNumeroGreaterThan(idAula, nuove)) {
                throw new AulaNonValidaException("numeroPostazioni",
                        "Non è possibile ridurre le postazioni a " + nuove + ": le postazioni da "
                                + (nuove + 1) + " a " + attuali + " hanno prenotazioni.");
            }
            List<Postazione> daEliminare = postazioneDAO.findByAulaIdAulaOrderByNumeroAsc(idAula).stream()
                    .filter(postazione -> postazione.getNumero() > nuove)
                    .toList();
            postazioneDAO.deleteAll(daEliminare);
        } else if (nuove > attuali) {
            // Aumento: si aggiungono le postazioni da attuali + 1 a nuove
            creaPostazioni(aula, attuali + 1, nuove);
        }

        aula.setNome(dati.nome());
        aula.setEdificio(dati.edificio());
        aula.setPiano(dati.piano());
        aula.setOrarioApertura(dati.apertura());
        aula.setOrarioChiusura(dati.chiusura());
        aula.setNumeroPostazioni(nuove);
        aulaDAO.save(aula);
    }

    /**
     * Elimina un'aula, soltanto se nessuna sua postazione ha prenotazioni (SDD): lo storico
     * delle prenotazioni deve restare consultabile (RF_GP_3). Le postazioni e le chiusure
     * dell'aula vengono eliminate dal database con essa (ON DELETE CASCADE).
     *
     * @throws AulaNonValidaException se l'aula non esiste o ha prenotazioni
     */
    @Transactional
    public void eliminaAula(int idAula) {
        Aula aula = aulaDAO.findById(idAula)
                .orElseThrow(() -> new AulaNonValidaException(null, "L'aula selezionata non esiste."));

        if (prenotazioneDAO.existsByPostazioneAulaIdAula(idAula)) {
            throw new AulaNonValidaException(null,
                    "Non è possibile eliminare l'aula “" + aula.getNome()
                            + "”: ha delle prenotazioni, che devono restare nello storico degli studenti.");
        }

        aulaDAO.delete(aula);
    }

    /** Crea le postazioni dell'aula con i numeri da "da" ad "a", estremi compresi. */
    private void creaPostazioni(Aula aula, int da, int a) {
        List<Postazione> postazioni = new ArrayList<>();
        for (int numero = da; numero <= a; numero++) {
            postazioni.add(new Postazione(aula, numero));
        }
        postazioneDAO.saveAll(postazioni);
    }

    // ------------------------------------------------------------------
    // Verifica dei dati del form, nell'ordine dei campi (RNF_U_3)
    // ------------------------------------------------------------------

    /** Dati dell'aula già verificati e convertiti. */
    private record DatiAula(String nome, String edificio, String piano,
                            LocalTime apertura, LocalTime chiusura, int postazioni) {
    }

    private DatiAula verificaDati(String nome, String edificio, String piano,
                                  String orarioApertura, String orarioChiusura, String numeroPostazioni) {
        String nomeVerificato = testo("nome", "Nome", nome, 80);
        String edificioVerificato = testo("edificio", "Edificio", edificio, 50);
        String pianoVerificato = testo("piano", "Piano", piano, 20);
        LocalTime apertura = orario("orarioApertura", "Orario di apertura", orarioApertura);
        LocalTime chiusura = orario("orarioChiusura", "Orario di chiusura", orarioChiusura);

        if (!chiusura.isAfter(apertura)) {
            throw new AulaNonValidaException("orarioChiusura",
                    "L'orario di chiusura deve essere successivo all'orario di apertura.");
        }

        int postazioni = numeroPostazioni(numeroPostazioni);
        return new DatiAula(nomeVerificato, edificioVerificato, pianoVerificato, apertura, chiusura, postazioni);
    }

    /** Campo di testo obbligatorio, senza spazi iniziali e finali, lungo al massimo "massimo" caratteri. */
    private static String testo(String campo, String etichetta, String valore, int massimo) {
        if (valore == null || valore.isBlank()) {
            throw new AulaNonValidaException(campo, "Il campo “" + etichetta + "” non è compilato.");
        }
        String testo = valore.trim();
        if (testo.length() > massimo) {
            throw new AulaNonValidaException(campo,
                    "Il campo “" + etichetta + "” può contenere al massimo " + massimo + " caratteri.");
        }
        return testo;
    }

    /** Orario obbligatorio nel formato hh:mm. */
    private static LocalTime orario(String campo, String etichetta, String valore) {
        if (valore == null || valore.isBlank()) {
            throw new AulaNonValidaException(campo, "Il campo “" + etichetta + "” non è compilato.");
        }
        try {
            return LocalTime.parse(valore.trim());
        } catch (DateTimeParseException e) {
            throw new AulaNonValidaException(campo,
                    "Il valore del campo “" + etichetta + "” non è un orario valido (hh:mm).");
        }
    }

    /** Numero di postazioni: obbligatorio, intero, tra 1 e MAX_POSTAZIONI. */
    private static int numeroPostazioni(String valore) {
        String etichetta = "Numero di postazioni";
        if (valore == null || valore.isBlank()) {
            throw new AulaNonValidaException("numeroPostazioni", "Il campo “" + etichetta + "” non è compilato.");
        }
        String testo = valore.trim();
        if (!testo.matches("-?\\d+")) {
            throw new AulaNonValidaException("numeroPostazioni",
                    "Il valore del campo “" + etichetta + "” non è un numero intero.");
        }
        String fuoriLimiti = "Il valore del campo “" + etichetta + "” è fuori dai limiti: deve essere compreso tra 1 e "
                + MAX_POSTAZIONI + ".";
        int numero;
        try {
            numero = Integer.parseInt(testo);
        } catch (NumberFormatException e) {
            // Intero troppo grande per un int: è comunque fuori dai limiti
            throw new AulaNonValidaException("numeroPostazioni", fuoriLimiti);
        }
        if (numero < 1 || numero > MAX_POSTAZIONI) {
            throw new AulaNonValidaException("numeroPostazioni", fuoriLimiti);
        }
        return numero;
    }
}