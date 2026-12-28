package it.unisa.studydesk.prenotazioni;

import java.time.format.DateTimeFormatter;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import it.unisa.studydesk.aule.AulaService;
import it.unisa.studydesk.model.Aula;

/**
 * ConcreteStrategy (ODD): l'aula della postazione è aperta.
 * <ul>
 *   <li>non è chiusa nella data richiesta, anche se il Gestore l'ha chiusa mentre lo studente
 *       stava prenotando (RF_GA_2, RF_GA_4);</li>
 *   <li>il suo orario di apertura contiene tutta la fascia richiesta (SDD, sottosistema Prenotazioni).</li>
 * </ul>
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Component
@Order(4)
public class VerificaAulaAperta implements VerificaPrenotazione {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Le chiusure appartengono al sottosistema Aule: si chiedono alla sua facade (ODD). */
    private final AulaService aulaService;

    public VerificaAulaAperta(AulaService aulaService) {
        this.aulaService = aulaService;
    }

    @Override
    public void verifica(RichiestaPrenotazione richiesta) {
        Aula aula = richiesta.postazione().getAula();

        // 1. L'aula non deve essere chiusa in quella data
        if (aulaService.isChiusa(aula.getIdAula(), richiesta.data())) {
            throw new PrenotazioneNonValidaException(
                    "L'aula " + aula.getNome() + " è chiusa il " + richiesta.data().format(FORMATO_DATA) + ".");
        }

        // 2. L'aula deve essere aperta per tutta la fascia oraria
        boolean apreInTempo = !aula.getOrarioApertura().isAfter(richiesta.oraInizio());
        boolean chiudeDopo = !aula.getOrarioChiusura().isBefore(richiesta.oraFine());
        if (!apreInTempo || !chiudeDopo) {
            throw new PrenotazioneNonValidaException(
                    "L'aula " + aula.getNome() + " è aperta dalle " + aula.getOrarioApertura()
                            + " alle " + aula.getOrarioChiusura() + ": scegli una fascia oraria compresa in questo orario.");
        }
    }
}
