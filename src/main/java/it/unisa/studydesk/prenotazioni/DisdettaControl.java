package it.unisa.studydesk.prenotazioni;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller del pulsante "Disdici" in Le mie prenotazioni (MU_5, RF_GP_3).
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Controller
public class DisdettaControl {

    private final PrenotazioneService prenotazioneService;

    public DisdettaControl(PrenotazioneService prenotazioneService) {
        this.prenotazioneService = prenotazioneService;
    }

    /** POST /prenotazioni/7/disdetta: disdice la prenotazione 7 e torna a Le mie prenotazioni. */
    @PostMapping("/prenotazioni/{idPrenotazione}/disdetta")
    public String disdici(@PathVariable int idPrenotazione,
                          Authentication autenticazione,
                          RedirectAttributes redirectAttributes) {
        try {
            prenotazioneService.disdici(autenticazione.getName(), idPrenotazione);
            redirectAttributes.addFlashAttribute("successo",
                    "Prenotazione disdetta: la postazione è di nuovo libera.");
        } catch (PrenotazioneNonValidaException e) {
            redirectAttributes.addFlashAttribute("errore", e.getMessage());
        }
        return "redirect:/prenotazioni/mie";
    }
}
