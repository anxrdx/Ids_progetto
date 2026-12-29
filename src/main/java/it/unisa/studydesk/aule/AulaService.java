package it.unisa.studydesk.aule;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.AulaDAO;
import it.unisa.studydesk.dao.ChiusuraDAO;
import it.unisa.studydesk.dao.PostazioneDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.Postazione;

/**
 * Facade del sottosistema (pattern Facade, ODD): aggiunta, modifica, eliminazione e visualizzazione delle aule; informazioni su aule, postazioni e chiusure per gli altri sottosistemi.
 *
 * <p>Proprietario: Giulia Nazzecone.</p>
 */
@Service
public class AulaService {

    private final AulaDAO aulaDAO;
    private final PostazioneDAO postazioneDAO;
    private final ChiusuraDAO chiusuraDAO;

    public AulaService(AulaDAO aulaDAO, PostazioneDAO postazioneDAO, ChiusuraDAO chiusuraDAO) {
        this.aulaDAO = aulaDAO;
        this.postazioneDAO = postazioneDAO;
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
     * L'aula con l'id indicato, se esiste.
     * Utilizzata da PrenotazioneService (piantina dell'aula, MU_4).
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
}
