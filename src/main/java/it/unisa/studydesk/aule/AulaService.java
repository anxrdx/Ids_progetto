package it.unisa.studydesk.aule;

import java.time.LocalDate;

import org.springframework.stereotype.Service;

/**
 * Facade del sottosistema (pattern Facade, ODD): aggiunta, modifica, eliminazione e visualizzazione delle aule; informazioni su aule, postazioni e chiusure per gli altri sottosistemi.
 *
 * <p>Proprietario: Giulia Nazzecone.</p>
 */
@Service
public class AulaService {

    /**
     * Indica se l'aula è chiusa nella data indicata.
     * Utilizzata da PrenotazioneService (VerificaAulaAperta, ODD).
     */
    public boolean isChiusa(int idAula, LocalDate data) {
        throw new UnsupportedOperationException("Da implementare (Giulia)");
    }
}
