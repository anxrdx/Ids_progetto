package it.unisa.studydesk.utenti;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller della pagina Gestione utenti (MU_8).
 * Per ora mostra la pagina statica; le operazioni tramite UtenteService saranno aggiunte con RF_GS_3.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Controller
public class GestioneUtentiControl {

    @GetMapping("/utenti")
    public String gestioneUtenti() {
        return "utenti/gestione";
    }
}