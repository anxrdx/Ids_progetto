package it.unisa.studydesk.scadenze;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.dao.StudenteDAO;
import it.unisa.studydesk.model.Prenotazione;
import it.unisa.studydesk.model.StatoPrenotazione;
import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;
import it.unisa.studydesk.regole.RegoleSistemaService;

/**
 * Facade del sottosistema (pattern Facade, ODD): operazioni automatiche eseguite dallo Scheduler: scadenza delle prenotazioni senza check-in, no-show, blocco e fine del blocco.
 *
 * <p>I metodi che cambiano i dati sono @Transactional e li chiama ScadenzaPrenotazioniTask
 * uno alla volta: così ogni prenotazione e ogni studente hanno la loro transazione (SDD).</p>
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Service
public class ScadenzeService {

    private final PrenotazioneDAO prenotazioneDAO;
    private final StudenteDAO studenteDAO;
    private final RegoleSistemaService regoleSistemaService;

    /** Orologio iniettato da Spring: nei test è fisso (TestClockConfig). */
    private final Clock clock;

    public ScadenzeService(PrenotazioneDAO prenotazioneDAO,
                           StudenteDAO studenteDAO,
                           RegoleSistemaService regoleSistemaService,
                           Clock clock) {
        this.prenotazioneDAO = prenotazioneDAO;
        this.studenteDAO = studenteDAO;
        this.regoleSistemaService = regoleSistemaService;
        this.clock = clock;
    }

    /** Id delle prenotazioni ancora "In attesa di check-in" con il termine per il check-in già passato. */
    @Transactional(readOnly = true)
    public List<Integer> trovaPrenotazioniScadute() {
        LocalDateTime adesso = LocalDateTime.now(clock);
        return prenotazioneDAO
                .findByStatoAndScadenzaCheckInBefore(StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, adesso)
                .stream()
                .map(Prenotazione::getIdPrenotazione)
                .toList();
    }

    /**
     * Mancata presenza (RF_GP_4): la prenotazione passa a "Scaduta" (la postazione torna libera)
     * e lo studente riceve un no-show. Al raggiungimento della soglia lo studente viene bloccato
     * per la durata del blocco; soglia e durata sono quelle vigenti adesso (SDD).
     *
     * @return vero se il no-show è stato registrato, falso se nel frattempo la prenotazione
     *         non era più in attesa di check-in (check-in o disdetta arrivati un attimo prima)
     */
    @Transactional
    public boolean registraNoShow(int idPrenotazione) {
        Prenotazione prenotazione = prenotazioneDAO.findById(idPrenotazione).orElse(null);
        if (prenotazione == null) {
            return false;
        }

        // 1. Aggiornamento condizionale: solo se è ancora "In attesa di check-in"
        int aggiornate = prenotazioneDAO.aggiornaStatoSe(idPrenotazione,
                StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.SCADUTA);
        if (aggiornate == 0) {
            return false;
        }

        // 2. Lo studente, con la riga bloccata: due no-show insieme non perdono un incremento
        Studente studente = studenteDAO.findByIdPerAggiornamento(prenotazione.getStudente().getIdUtente())
                .orElseThrow();

        // 3. Un no-show in più
        studente.setNumeroNoShow(studente.getNumeroNoShow() + 1);

        // 4. Soglia raggiunta: blocco (solo se non è già bloccato, il blocco non si allunga)
        int soglia = regoleSistemaService.getNumeroNoShowBlocco();
        if (studente.getNumeroNoShow() >= soglia && studente.getStato() == StatoUtente.ATTIVO) {
            LocalDateTime adesso = LocalDateTime.now(clock);
            studente.setStato(StatoUtente.BLOCCATO);
            studente.setFineBlocco(adesso.plusDays(regoleSistemaService.getDurataBlocco()));
        }

        studenteDAO.save(studente);
        return true;
    }

    /** Id degli studenti bloccati il cui blocco è già finito. */
    @Transactional(readOnly = true)
    public List<Integer> trovaStudentiDaSbloccare() {
        LocalDateTime adesso = LocalDateTime.now(clock);
        return studenteDAO.findByStatoAndFineBloccoBefore(StatoUtente.BLOCCATO, adesso)
                .stream()
                .map(Studente::getIdUtente)
                .toList();
    }

    /**
     * Fine del blocco (SDD): lo studente torna "Attivo" e il contatore di no-show si azzera,
     * con lo stesso effetto dello sblocco manuale dell'Amministratore (RF_GS_3).
     *
     * @return vero se lo studente è stato sbloccato
     */
    @Transactional
    public boolean sbloccaStudente(int idStudente) {
        Studente studente = studenteDAO.findByIdPerAggiornamento(idStudente).orElse(null);
        LocalDateTime adesso = LocalDateTime.now(clock);

        // Si ricontrolla con la riga bloccata: l'Amministratore potrebbe averlo già sbloccato
        boolean bloccoFinito = studente != null
                && studente.getStato() == StatoUtente.BLOCCATO
                && studente.getFineBlocco() != null
                && !studente.getFineBlocco().isAfter(adesso);
        if (!bloccoFinito) {
            return false;
        }

        studente.setStato(StatoUtente.ATTIVO);
        studente.setNumeroNoShow(0);
        studente.setFineBlocco(null);
        studenteDAO.save(studente);
        return true;
    }
}
