
package it.unisa.studydesk.aule;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.AulaDAO;
import it.unisa.studydesk.dao.ChiusuraDAO;
import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.Chiusura;
import it.unisa.studydesk.model.Prenotazione;
import it.unisa.studydesk.model.StatoPrenotazione;

@Service
public class ChiusuraService {

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AulaDAO aulaDAO;
    private final ChiusuraDAO chiusuraDAO;
    private final PrenotazioneDAO prenotazioneDAO;
    private final Clock clock;

    public ChiusuraService(AulaDAO aulaDAO,
                           ChiusuraDAO chiusuraDAO,
                           PrenotazioneDAO prenotazioneDAO,
                           Clock clock) {
        this.aulaDAO = aulaDAO;
        this.chiusuraDAO = chiusuraDAO;
        this.prenotazioneDAO = prenotazioneDAO;
        this.clock = clock;
    }

    /**
     * Conta le prenotazioni attive che verrebbero annullate
     * chiudendo l'aula nella data indicata.
     * Non effettua controlli sulla validità della data.
     */
    @Transactional(readOnly = true)
    public int contaPrenotazioniAttive(Integer idAula, LocalDate data) {

        if (idAula == null || data == null) {
            return 0;
        }

        if (!aulaDAO.existsById(idAula)) {
            throw new IllegalArgumentException(
                    "L'aula selezionata non esiste.");
        }

        return prenotazioneDAO
                .findByPostazioneAulaIdAulaAndDataAndStatoIn(
                        idAula, data, StatoPrenotazione.ATTIVE)
                .size();
    }

    /**
     * Registra la chiusura e annulla le prenotazioni attive.
     *
     * @return numero di prenotazioni annullate
     */
    @Transactional
    public int chiudiAula(Integer idAula, LocalDate data, String motivo) {

        // 1. Verifica dei campi obbligatori
        if (idAula == null) {
            throw new IllegalArgumentException(
                    "Il campo “Aula” non è compilato.");
        }

        if (data == null) {
            throw new IllegalArgumentException(
                    "Il campo “Data” non è compilato.");
        }

        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException(
                    "Il campo “Motivo” non è compilato.");
        }

        if (motivo.length() > 255) {
            throw new IllegalArgumentException(
                    "Il motivo non può superare 255 caratteri.");
        }

        // 2. Verifica che la data non sia passata
        if (data.isBefore(LocalDate.now(clock))) {
            throw new IllegalArgumentException(
                    "Non è possibile chiudere un'aula in una data già passata.");
        }

        // 3. Verifica che l'aula esista
        Aula aula = aulaDAO.findById(idAula)
                .orElseThrow(() -> new IllegalArgumentException(
                        "L'aula selezionata non esiste."));

        // 4. Verifica che non esista già una chiusura
        if (chiusuraDAO.existsByAulaIdAulaAndData(idAula, data)) {
            throw new IllegalArgumentException(
                    "Esiste già una chiusura per l'aula "
                            + aula.getNome()
                            + " in data "
                            + data.format(FORMATO_DATA)
                            + ".");
        }

        // 5. Recupera le prenotazioni ancora attive
        List<Prenotazione> prenotazioni = prenotazioneDAO
                .findByPostazioneAulaIdAulaAndDataAndStatoIn(
                        idAula, data, StatoPrenotazione.ATTIVE);

        // 6. Registra la chiusura
        Chiusura chiusura = new Chiusura(aula, data, motivo.trim());
        chiusuraDAO.save(chiusura);

        // 7. Annulla le prenotazioni attive
        for (Prenotazione prenotazione : prenotazioni) {
            prenotazione.setStato(StatoPrenotazione.ANNULLATA);
        }

        prenotazioneDAO.saveAll(prenotazioni);

        // 8. Restituisce il numero di prenotazioni annullate
        return prenotazioni.size();
    }

    /**
     * Restituisce le chiusure programmate dalla data corrente in poi.
     */
    @Transactional(readOnly = true)
    public List<Chiusura> getChiusureProgrammate() {
        return chiusuraDAO.findByDataGreaterThanEqualOrderByDataAsc(
                LocalDate.now(clock));
    }
}
