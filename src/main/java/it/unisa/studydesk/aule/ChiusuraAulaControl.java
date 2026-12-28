package it.unisa.studydesk.aule;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller della pagina Chiudi aula (MU_7), unico control di UC_GA_1.
 * Per ora mostra la pagina statica; la chiusura tramite ChiusuraService sarà aggiunta con UC_GA_1.
 *
 * <p>Proprietaria: Giulia Nazzecone.</p>
 */
@Controller
public class ChiusuraAulaControl {

    @GetMapping("/aule/chiusure")
    public String chiudiAula() {
        return "aule/chiudi";
    }
}