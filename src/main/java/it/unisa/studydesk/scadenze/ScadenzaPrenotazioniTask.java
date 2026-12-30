package it.unisa.studydesk.scadenze;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Task schedulato (SDD, sottosistema Scadenze e No-show; RF_GP_4, RNF_P_2).
 *
 * <p>Ogni 30 secondi, senza che nessun utente faccia nulla:</p>
 * <ol>
 *   <li>porta a "Scaduta" le prenotazioni senza check-in con il termine passato e registra i no-show;</li>
 *   <li>sblocca gli studenti il cui blocco è finito.</li>
 * </ol>
 *
 * <p>La prima esecuzione parte subito all'avvio dell'applicazione: è il ciclo di recupero per
 * le scadenze maturate mentre il sistema era spento (UCBC_1).</p>
 *
 * <p>Ogni prenotazione e ogni studente sono elaborati in una transazione separata (SDD):
 * se uno dà errore, gli altri vengono elaborati lo stesso e quello sbagliato si riprova
 * al giro successivo.</p>
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Component
public class ScadenzaPrenotazioniTask {

    private static final Logger LOG = LoggerFactory.getLogger(ScadenzaPrenotazioniTask.class);

    private final ScadenzeService scadenzeService;

    public ScadenzaPrenotazioniTask(ScadenzeService scadenzeService) {
        this.scadenzeService = scadenzeService;
    }

    /**
     * fixedDelay = 30000: dopo la fine di un giro si aspettano 30 secondi e si riparte.
     * Così una prenotazione scade al massimo 30 secondi dopo il termine, entro il minuto di RNF_P_2.
     * initialDelay = 0: il primo giro (il recupero) parte subito all'avvio.
     */
    @Scheduled(initialDelay = 0, fixedDelay = 30_000)
    public void eseguiCiclo() {

        // 1. Prenotazioni scadute → "Scaduta" + no-show (ed eventuale blocco)
        for (Integer idPrenotazione : scadenzeService.trovaPrenotazioniScadute()) {
            try {
                scadenzeService.registraNoShow(idPrenotazione);   // ognuna nella sua transazione
            } catch (RuntimeException e) {
                LOG.warn("Prenotazione {} non elaborata, si riprova al prossimo giro: {}",
                        idPrenotazione, e.getMessage());
            }
        }

        // 2. Studenti con il blocco finito → "Attivo"
        for (Integer idStudente : scadenzeService.trovaStudentiDaSbloccare()) {
            try {
                scadenzeService.sbloccaStudente(idStudente);
            } catch (RuntimeException e) {
                LOG.warn("Studente {} non sbloccato, si riprova al prossimo giro: {}",
                        idStudente, e.getMessage());
            }
        }
    }
}
