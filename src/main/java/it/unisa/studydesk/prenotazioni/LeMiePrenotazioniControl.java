package it.unisa.studydesk.prenotazioni;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller della pagina Le mie prenotazioni (MU_5, RF_GP_3).
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Controller
public class LeMiePrenotazioniControl {

    private final PrenotazioneService prenotazioneService;

    public LeMiePrenotazioniControl(PrenotazioneService prenotazioneService) {
        this.prenotazioneService = prenotazioneService;
    }

    /** GET /prenotazioni/mie: prenotazione in corso, prossime, storico e no-show. */
    @GetMapping("/prenotazioni/mie")
    public String leMiePrenotazioni(Authentication autenticazione, Model model) {
        // autenticazione.getName() è l'e-mail con cui lo studente ha fatto login
        LeMiePrenotazioni prenotazioni = prenotazioneService.getLeMiePrenotazioni(autenticazione.getName());
        model.addAttribute("prenotazioni", prenotazioni);
        return "prenotazioni/mie";
    }
}
