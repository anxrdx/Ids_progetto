package it.unisa.studydesk.prenotazioni;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller del pulsante "Sono arrivato" in Le mie prenotazioni (MU_5, RF_GP_4).
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Controller
public class CheckInControl {

    private final PrenotazioneService prenotazioneService;

    public CheckInControl(PrenotazioneService prenotazioneService) {
        this.prenotazioneService = prenotazioneService;
    }

    /** POST /prenotazioni/7/check-in: conferma la presenza per la prenotazione 7. */
    @PostMapping("/prenotazioni/{idPrenotazione}/check-in")
    public String checkIn(@PathVariable int idPrenotazione,
                          Authentication autenticazione,
                          RedirectAttributes redirectAttributes) {
        try {
            prenotazioneService.checkIn(autenticazione.getName(), idPrenotazione);
            redirectAttributes.addFlashAttribute("successo",
                    "Check-in effettuato: la prenotazione è confermata.");
        } catch (PrenotazioneNonValidaException e) {
            redirectAttributes.addFlashAttribute("errore", e.getMessage());
        }
        return "redirect:/prenotazioni/mie";
    }
}
