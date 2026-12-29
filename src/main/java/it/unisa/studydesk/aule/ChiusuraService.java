
package it.unisa.studydesk.aule;

import java.time.Clock;
import java.time.LocalDate;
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
     */
    @Transactional(readOnly = true)
    public int contaPrenotazioniAttive(Integer idAula, LocalDate data) {
        validaAulaEData(idAula, data);

        if (!aulaDAO.existsById(idAula)) {
            throw new IllegalArgumentException("L'aula selezionata non esiste.");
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

        // 1. Verifica che tutti i campi obbligatori siano presenti
        if (idAula == null) {
            throw new IllegalArgumentException(
                    "Devi selezionare un'aula.");
        }

        if (data == null) {
            throw new IllegalArgumentException(
                    "Devi indicare una data.");
        }

        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException(
                    "Il motivo della chiusura è obbligatorio.");
        }

        if (motivo.length() > 255) {
            throw new IllegalArgumentException(
                    "Il motivo non può superare 255 caratteri.");
        }

        // 2. Verifica che la data non sia passata
        if (data.isBefore(LocalDate.now(clock))) {
            throw new IllegalArgumentException(
                    "Non è possibile chiudere un'aula per una data passata.");
        }

        // 3. Verifica che l'aula esista
        Aula aula = aulaDAO.findById(idAula)
                .orElseThrow(() -> new IllegalArgumentException(
                        "L'aula selezionata non esiste."));

        // 4. Verifica che non esista già una chiusura
        if (chiusuraDAO.existsByAulaIdAulaAndData(idAula, data)) {
            throw new IllegalArgumentException(
                    "L'aula risulta già chiusa nella data selezionata.");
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

    /**
     * Controlla che l'aula sia indicata e che la data non sia passata.
     */
    private void validaAulaEData(Integer idAula, LocalDate data) {
        if (idAula == null) {
            throw new IllegalArgumentException(
                    "Devi selezionare un'aula.");
        }

        if (data == null) {
            throw new IllegalArgumentException(
                    "Devi indicare una data.");
        }

        if (data.isBefore(LocalDate.now(clock))) {
            throw new IllegalArgumentException(
                    "Non è possibile chiudere un'aula per una data passata.");
        }
    }
}
