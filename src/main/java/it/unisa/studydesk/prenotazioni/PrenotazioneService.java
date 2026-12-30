package it.unisa.studydesk.prenotazioni;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.aule.AulaService;
import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.dao.StudenteDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.Postazione;
import it.unisa.studydesk.model.Prenotazione;
import it.unisa.studydesk.model.StatoPrenotazione;
import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;
import it.unisa.studydesk.regole.RegoleSistemaService;

/**
 * Facade del sottosistema (pattern Facade, ODD): ricerca delle aule disponibili, prenotazione di una postazione (UC_GP_1) con le verifiche del pattern Strategy, le mie prenotazioni, disdetta e check-in.
 *
 * <p>Nel pattern Strategy questa classe è il Context: applica le verifiche
 * senza conoscere come sono fatte dentro.</p>
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Service
public class PrenotazioneService {

    private final PrenotazioneDAO prenotazioneDAO;
    private final StudenteDAO studenteDAO;
    private final AulaService aulaService;
    private final RegoleSistemaService regoleSistemaService;

    /** Tutte le verifiche, nell'ordine di @Order: le usa prenota (ODD). */
    private final List<VerificaPrenotazione> verifiche;

    /** Le due verifiche che servono anche alla ricerca e alla piantina. */
    private final VerificaDatiRichiesta verificaDatiRichiesta;
    private final VerificaDurataMassima verificaDurataMassima;

    /** Orologio iniettato da Spring: serve a sapere "adesso" per check-in e disdetta. */
    private final Clock clock;

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Spring passa da solo tutti questi oggetti al costruttore (iniezione delle dipendenze).
     * Per "List<VerificaPrenotazione>" Spring cerca tutte le classi @Component che implementano
     * VerificaPrenotazione e le mette nella lista ordinate secondo @Order(1), @Order(2), ...
     */
    public PrenotazioneService(PrenotazioneDAO prenotazioneDAO,
                               StudenteDAO studenteDAO,
                               AulaService aulaService,
                               RegoleSistemaService regoleSistemaService,
                               List<VerificaPrenotazione> verifiche,
                               VerificaDatiRichiesta verificaDatiRichiesta,
                               VerificaDurataMassima verificaDurataMassima,
                               Clock clock) {
        this.prenotazioneDAO = prenotazioneDAO;
        this.studenteDAO = studenteDAO;
        this.aulaService = aulaService;
        this.regoleSistemaService = regoleSistemaService;
        this.verifiche = verifiche;
        this.verificaDatiRichiesta = verificaDatiRichiesta;
        this.verificaDurataMassima = verificaDurataMassima;
        this.clock = clock;
    }

    /**
     * Ricerca delle aule disponibili (RF_GP_1, «Cercare le aule disponibili», MU_3).
     *
     * <p>Restituisce le aule aperte nella fascia oraria richiesta, ciascuna con i posti liberi
     * sul totale. Un'aula chiusa nella data cercata compare come "Chiusa", con 0 posti liberi
     * (RF_GA_4). Un'aula che in quella fascia oraria non è aperta (es. apre alle 10:00 e la
     * ricerca parte alle 09:00) non compare.</p>
     *
     * @throws PrenotazioneNonValidaException se data e orari non sono validi o la fascia
     *                                        supera la durata massima
     */
    @Transactional(readOnly = true)
    public List<AulaDisponibile> cercaAuleDisponibili(LocalDate data, LocalTime oraInizio, LocalTime oraFine) {

        // 1. Controllo dei dati della ricerca (pattern Strategy, ODD)
        controllaFascia(data, oraInizio, oraFine);

        // 2. Per ogni aula si prepara la scheda da mostrare
        List<AulaDisponibile> risultati = new ArrayList<>();

        for (Aula aula : aulaService.getAule()) {

            // L'aula deve essere aperta per tutta la fascia richiesta
            if (!apertaNellaFascia(aula, oraInizio, oraFine)) {
                continue;   // passa all'aula successiva
            }

            boolean chiusa = aulaService.isChiusa(aula.getIdAula(), data);

            int postiLiberi = 0;
            if (!chiusa) {
                long occupate = prenotazioneDAO.contaPostazioniOccupate(
                        aula.getIdAula(), data, oraInizio, oraFine, StatoPrenotazione.ATTIVE);
                postiLiberi = aula.getNumeroPostazioni() - (int) occupate;
            }

            risultati.add(new AulaDisponibile(
                    aula.getIdAula(),
                    aula.getNome(),
                    aula.getEdificio(),
                    aula.getPiano(),
                    aula.getOrarioApertura(),
                    aula.getOrarioChiusura(),
                    aula.getNumeroPostazioni(),
                    postiLiberi,
                    chiusa));
        }

        return risultati;
    }

    /**
     * Piantina dell'aula (UC_GP_1, passo 2; MU_4): tutte le postazioni, ognuna libera
     * o occupata nella data e fascia oraria scelte.
     *
     * @throws PrenotazioneNonValidaException se l'aula non esiste o data e orari non sono validi
     */
    @Transactional(readOnly = true)
    public PiantinaAula getPiantina(int idAula, LocalDate data, LocalTime oraInizio, LocalTime oraFine) {

        // 1. Stessi controlli della ricerca: i dati arrivano dall'indirizzo della pagina
        controllaFascia(data, oraInizio, oraFine);

        // 2. L'aula, chiesta al sottosistema Aule (ODD)
        Aula aula = aulaService.getAula(idAula)
                .orElseThrow(() -> new PrenotazioneNonValidaException("L'aula richiesta non esiste."));

        boolean chiusa = aulaService.isChiusa(idAula, data);

        // 3. Le postazioni occupate in quella fascia
        List<Integer> occupate = prenotazioneDAO.trovaPostazioniOccupate(
                idAula, data, oraInizio, oraFine, StatoPrenotazione.ATTIVE);

        // 4. Ogni postazione dell'aula diventa una casella della piantina
        List<PostazioneMappa> mappa = new ArrayList<>();
        for (Postazione postazione : aulaService.getPostazioni(idAula)) {
            boolean libera = !occupate.contains(postazione.getIdPostazione());
            mappa.add(new PostazioneMappa(postazione.getIdPostazione(), postazione.getNumero(), libera));
        }

        return new PiantinaAula(aula.getIdAula(), aula.getNome(), aula.getEdificio(), aula.getPiano(),
                chiusa, mappa, regoleSistemaService.getTempoCheckIn());
    }

    /**
     * Prenotazione di una postazione (UC_GP_1, passi 4 e 5; RF_GP_2).
     *
     * <p>Tutto avviene in una sola transazione (@Transactional):</p>
     * <ol>
     *   <li>blocca la riga della postazione e quella dello studente (lock esclusivo, SDD):
     *       se un altro studente sta confermando la stessa postazione, si aspetta che finisca;</li>
     *   <li>applica in ordine le 6 verifiche del pattern Strategy;</li>
     *   <li>salva la prenotazione "In attesa di check-in" con il termine per il check-in.</li>
     * </ol>
     * <p>Se una verifica lancia l'eccezione, la transazione viene annullata e non si salva nulla.</p>
     *
     * @param emailStudente e-mail dello studente che ha fatto login
     * @return la prenotazione salvata
     * @throws PrenotazioneNonValidaException con il messaggio da mostrare se una verifica fallisce
     */
    @Transactional
    public Prenotazione prenota(String emailStudente, int idPostazione,
                                LocalDate data, LocalTime oraInizio, LocalTime oraFine) {

        // 1. Lock: prima la postazione, poi lo studente (sempre in questo ordine)
        Postazione postazione = aulaService.getPostazionePerPrenotazione(idPostazione)
                .orElseThrow(() -> new PrenotazioneNonValidaException("La postazione richiesta non esiste."));

        Studente studente = studenteDAO.findByEmailPerAggiornamento(emailStudente)
                .orElseThrow(() -> new PrenotazioneNonValidaException("Solo uno studente può prenotare."));

        // 2. Le 6 verifiche, una dopo l'altra (pattern Strategy, ODD)
        RichiestaPrenotazione richiesta =
                new RichiestaPrenotazione(studente, postazione, data, oraInizio, oraFine);
        for (VerificaPrenotazione verifica : verifiche) {
            verifica.verifica(richiesta);   // se non va bene, lancia l'eccezione e ci si ferma qui
        }

        // 3. Termine per il check-in = inizio + tempo massimo per il check-in (SDD)
        //    es. inizio 09:00 e 15 minuti → check-in entro le 09:15
        int minutiCheckIn = regoleSistemaService.getTempoCheckIn();
        LocalDateTime scadenzaCheckIn = LocalDateTime.of(data, oraInizio).plusMinutes(minutiCheckIn);

        // 4. Salvataggio: il costruttore imposta lo stato "In attesa di check-in"
        Prenotazione prenotazione =
                new Prenotazione(studente, postazione, data, oraInizio, oraFine, scadenzaCheckIn);
        return prenotazioneDAO.save(prenotazione);
    }

    /**
     * Le mie prenotazioni (RF_GP_3, MU_5): le prenotazioni dello studente divise in
     * "in corso", "prossime" e "storico", con il contatore di no-show.
     *
     * <p>Come si decide il gruppo, guardando "adesso":</p>
     * <ul>
     *   <li>in corso: attiva ("In attesa di check-in" o "Confermata") e adesso è tra inizio e fine;</li>
     *   <li>prossime: attiva e non ancora iniziata;</li>
     *   <li>storico: tutto il resto (finita, scaduta o annullata).</li>
     * </ul>
     */
    @Transactional(readOnly = true)
    public LeMiePrenotazioni getLeMiePrenotazioni(String emailStudente) {
        Studente studente = studenteDAO.findByEmail(emailStudente)
                .orElseThrow(() -> new PrenotazioneNonValidaException("Solo uno studente ha delle prenotazioni."));
        LocalDateTime adesso = LocalDateTime.now(clock);

        PrenotazioneRiga inCorso = null;
        List<PrenotazioneRiga> prossime = new ArrayList<>();
        List<PrenotazioneRiga> storico = new ArrayList<>();

        // Il DAO le restituisce dalla più recente alla più vecchia
        for (Prenotazione prenotazione : prenotazioneDAO.findByStudenteIdUtenteOrderByDataDescOraInizioDesc(
                studente.getIdUtente())) {

            LocalDateTime inizio = LocalDateTime.of(prenotazione.getData(), prenotazione.getOraInizio());
            LocalDateTime fine = LocalDateTime.of(prenotazione.getData(), prenotazione.getOraFine());
            boolean attiva = StatoPrenotazione.ATTIVE.contains(prenotazione.getStato());
            PrenotazioneRiga riga = creaRiga(prenotazione, adesso);

            if (attiva && !adesso.isBefore(inizio) && adesso.isBefore(fine)) {
                inCorso = riga;
            } else if (attiva && adesso.isBefore(inizio)) {
                prossime.add(riga);
            } else {
                storico.add(riga);
            }
        }

        // Le prossime si mostrano dalla più vicina: si gira l'ordine del DAO
        Collections.reverse(prossime);

        LocalDateTime fineBlocco = null;
        if (studente.getStato() == StatoUtente.BLOCCATO) {
            fineBlocco = studente.getFineBlocco();
        }

        return new LeMiePrenotazioni(studente.getMatricola(), inCorso, prossime, storico,
                studente.getNumeroNoShow(), regoleSistemaService.getNumeroNoShowBlocco(),
                regoleSistemaService.getDurataBlocco(), fineBlocco);
    }

    /**
     * Disdetta (RF_GP_3): la prenotazione passa da "In attesa di check-in" ad "Annullata"
     * e la postazione torna libera.
     *
     * <p>Si può disdire solo una propria prenotazione ancora in attesa di check-in, e non dopo
     * il termine per il check-in (altrimenti si eviterebbe il no-show disdicendo in ritardo).</p>
     *
     * @throws PrenotazioneNonValidaException se la prenotazione non è dello studente o non è disdicibile
     */
    @Transactional
    public void disdici(String emailStudente, int idPrenotazione) {
        Prenotazione prenotazione = prenotazioneDelloStudente(emailStudente, idPrenotazione);
        LocalDateTime adesso = LocalDateTime.now(clock);

        boolean inAttesa = prenotazione.getStato() == StatoPrenotazione.IN_ATTESA_DI_CHECK_IN;
        if (!inAttesa || adesso.isAfter(prenotazione.getScadenzaCheckIn())) {
            throw new PrenotazioneNonValidaException(
                    "Puoi disdire solo una prenotazione ancora in attesa di check-in.");
        }

        // Aggiornamento condizionale (SDD): se nel frattempo lo Scheduler l'ha fatta scadere, 0 righe
        int aggiornate = prenotazioneDAO.aggiornaStatoSe(idPrenotazione,
                StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.ANNULLATA);
        if (aggiornate == 0) {
            throw new PrenotazioneNonValidaException(
                    "Puoi disdire solo una prenotazione ancora in attesa di check-in.");
        }
    }

    /**
     * Check-in con il pulsante "Sono arrivato" (RF_GP_4): possibile dall'inizio della prenotazione
     * fino al termine per il check-in; la prenotazione passa a "Confermata".
     *
     * @throws PrenotazioneNonValidaException se è troppo presto, troppo tardi o la prenotazione
     *                                        non è più in attesa di check-in
     */
    @Transactional
    public void checkIn(String emailStudente, int idPrenotazione) {
        Prenotazione prenotazione = prenotazioneDelloStudente(emailStudente, idPrenotazione);
        LocalDateTime adesso = LocalDateTime.now(clock);
        LocalDateTime inizio = LocalDateTime.of(prenotazione.getData(), prenotazione.getOraInizio());

        // 1. Deve essere ancora in attesa di check-in
        if (prenotazione.getStato() != StatoPrenotazione.IN_ATTESA_DI_CHECK_IN) {
            throw new PrenotazioneNonValidaException("Questa prenotazione non è in attesa di check-in.");
        }

        // 2. Non prima dell'inizio
        if (adesso.isBefore(inizio)) {
            throw new PrenotazioneNonValidaException("Il check-in sarà disponibile dalle "
                    + prenotazione.getOraInizio() + " del " + prenotazione.getData().format(FORMATO_DATA) + ".");
        }

        // 3. Non dopo il termine per il check-in
        if (adesso.isAfter(prenotazione.getScadenzaCheckIn())) {
            throw new PrenotazioneNonValidaException("Il tempo per il check-in è scaduto alle "
                    + prenotazione.getScadenzaCheckIn().toLocalTime() + ".");
        }

        // 4. Aggiornamento condizionale (SDD): se lo Scheduler è arrivato prima, 0 righe
        int aggiornate = prenotazioneDAO.aggiornaStatoSe(idPrenotazione,
                StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.CONFERMATA);
        if (aggiornate == 0) {
            throw new PrenotazioneNonValidaException("Il tempo per il check-in è scaduto.");
        }
    }

    /** La prenotazione con l'id indicato, solo se appartiene allo studente che ha fatto login. */
    private Prenotazione prenotazioneDelloStudente(String emailStudente, int idPrenotazione) {
        Prenotazione prenotazione = prenotazioneDAO.findById(idPrenotazione)
                .orElseThrow(() -> new PrenotazioneNonValidaException("La prenotazione indicata non esiste."));

        // Uno studente non può disdire o confermare la prenotazione di un altro
        if (!prenotazione.getStudente().getEmail().equals(emailStudente)) {
            throw new PrenotazioneNonValidaException("La prenotazione indicata non esiste.");
        }
        return prenotazione;
    }

    /** Trasforma una prenotazione nella riga da mostrare in MU_5. */
    private PrenotazioneRiga creaRiga(Prenotazione prenotazione, LocalDateTime adesso) {
        LocalDateTime inizio = LocalDateTime.of(prenotazione.getData(), prenotazione.getOraInizio());
        LocalDateTime scadenza = prenotazione.getScadenzaCheckIn();
        boolean inAttesa = prenotazione.getStato() == StatoPrenotazione.IN_ATTESA_DI_CHECK_IN;

        // "Sono arrivato" è attivo dall'inizio fino al termine per il check-in
        boolean checkInAperto = inAttesa && !adesso.isBefore(inizio) && !adesso.isAfter(scadenza);
        // "Disdici" è attivo finché la prenotazione è in attesa e il termine non è passato
        boolean disdicibile = inAttesa && !adesso.isAfter(scadenza);

        long minutiRimasti = checkInAperto ? Duration.between(adesso, scadenza).toMinutes() : 0;

        Postazione postazione = prenotazione.getPostazione();
        Aula aula = postazione.getAula();
        return new PrenotazioneRiga(prenotazione.getIdPrenotazione(), aula.getNome(), aula.getEdificio(),
                aula.getPiano(), postazione.getNumero(), prenotazione.getData(), prenotazione.getOraInizio(),
                prenotazione.getOraFine(), prenotazione.getStato(), disdicibile, checkInAperto, minutiRimasti);
    }

    /** Verifiche su data, orari e durata massima, usate da ricerca e piantina. */
    private void controllaFascia(LocalDate data, LocalTime oraInizio, LocalTime oraFine) {
        RichiestaPrenotazione richiesta = RichiestaPrenotazione.perRicerca(data, oraInizio, oraFine);
        verificaDatiRichiesta.verifica(richiesta);
        verificaDurataMassima.verifica(richiesta);
    }

    /** Vero se l'aula apre entro l'inizio della fascia e chiude non prima della fine. */
    private boolean apertaNellaFascia(Aula aula, LocalTime oraInizio, LocalTime oraFine) {
        boolean apreInTempo = !aula.getOrarioApertura().isAfter(oraInizio);
        boolean chiudeDopo = !aula.getOrarioChiusura().isBefore(oraFine);
        return apreInTempo && chiudeDopo;
    }
}
