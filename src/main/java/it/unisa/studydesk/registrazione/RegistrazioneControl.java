package it.unisa.studydesk.registrazione;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller della pagina Registrazione (MU_2).
 * Per ora mostra la pagina statica; la registrazione tramite RegistrazioneService sarà aggiunta con RF_GS_1.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Controller
public class RegistrazioneControl {

    @GetMapping("/registrazione")
    public String registrazione() {
        return "registrazione/registrazione";
    }
}