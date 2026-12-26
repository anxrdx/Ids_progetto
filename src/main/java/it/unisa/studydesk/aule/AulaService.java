package it.unisa.studydesk.aule;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.AulaDAO;
import it.unisa.studydesk.dao.ChiusuraDAO;
import it.unisa.studydesk.model.Aula;

/**
 * Facade del sottosistema (pattern Facade, ODD): aggiunta, modifica, eliminazione e visualizzazione delle aule; informazioni su aule, postazioni e chiusure per gli altri sottosistemi.
 *
 * <p>Proprietario: Giulia Nazzecone.</p>
 */
@Service
public class AulaService {

    private final AulaDAO aulaDAO;
    private final ChiusuraDAO chiusuraDAO;

    public AulaService(AulaDAO aulaDAO, ChiusuraDAO chiusuraDAO) {
        this.aulaDAO = aulaDAO;
        this.chiusuraDAO = chiusuraDAO;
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
     * Indica se l'aula è chiusa nella data indicata.
     * Utilizzata da PrenotazioneService (ricerca delle aule e VerificaAulaAperta, ODD).
     */
    @Transactional(readOnly = true)
    public boolean isChiusa(int idAula, LocalDate data) {
        return chiusuraDAO.existsByAulaIdAulaAndData(idAula, data);
    }
}
