package it.unisa.studydesk.prenotazioni;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.aule.AulaService;
import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.StatoPrenotazione;

/**
 * Facade del sottosistema (pattern Facade, ODD): ricerca delle aule disponibili, prenotazione di una postazione (UC_GP_1) con le verifiche del pattern Strategy, le mie prenotazioni, disdetta e check-in.
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Service
public class PrenotazioneService {

    private final PrenotazioneDAO prenotazioneDAO;
    private final AulaService aulaService;
    private final VerificaDatiRichiesta verificaDatiRichiesta;
    private final VerificaDurataMassima verificaDurataMassima;

    /** Spring passa da solo tutti questi oggetti al costruttore (iniezione delle dipendenze). */
    public PrenotazioneService(PrenotazioneDAO prenotazioneDAO,
                               AulaService aulaService,
                               VerificaDatiRichiesta verificaDatiRichiesta,
                               VerificaDurataMassima verificaDurataMassima) {
        this.prenotazioneDAO = prenotazioneDAO;
        this.aulaService = aulaService;
        this.verificaDatiRichiesta = verificaDatiRichiesta;
        this.verificaDurataMassima = verificaDurataMassima;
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
        RichiestaPrenotazione richiesta = RichiestaPrenotazione.perRicerca(data, oraInizio, oraFine);
        verificaDatiRichiesta.verifica(richiesta);
        verificaDurataMassima.verifica(richiesta);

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

    /** Vero se l'aula apre entro l'inizio della fascia e chiude non prima della fine. */
    private boolean apertaNellaFascia(Aula aula, LocalTime oraInizio, LocalTime oraFine) {
        boolean apreInTempo = !aula.getOrarioApertura().isAfter(oraInizio);
        boolean chiudeDopo = !aula.getOrarioChiusura().isBefore(oraFine);
        return apreInTempo && chiudeDopo;
    }
}
