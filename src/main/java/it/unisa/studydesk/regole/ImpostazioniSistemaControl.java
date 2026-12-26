package it.unisa.studydesk.regole;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller della pagina Impostazioni di sistema (MU_9), unico control di UC_GS_1.
 * Per ora mostra la pagina statica; la modifica tramite RegoleSistemaService sarà aggiunta con UC_GS_1.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Controller
public class ImpostazioniSistemaControl {

    @GetMapping("/regole")
    public String impostazioniSistema() {
        return "regole/impostazioni";
    }
}