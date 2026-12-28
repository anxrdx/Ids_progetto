package it.unisa.studydesk.aule;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller della pagina Gestione aule (MU_6).
 * Per ora mostra la pagina statica; le operazioni su AulaService saranno aggiunte con RF_GA_1.
 *
 * <p>Proprietaria: Giulia Nazzecone.</p>
 */
@Controller
public class GestioneAuleControl {

    @GetMapping("/aule")
    public String gestioneAule() {
        return "aule/gestione";
    }
}