package it.unisa.studydesk.autenticazione;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Mostra la pagina di login (MU_1) e, dopo l'accesso, porta l'utente alla prima pagina
 * del proprio ruolo, come nei navigational path del RAD (NP_3 Gestore, NP_4 Amministratore).
 * La verifica delle credenziali è eseguita da Spring Security con AutenticazioneService.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Controller
public class LoginControl {

    @GetMapping("/login")
    public String login() {
        return "autenticazione/login";
    }

    @GetMapping("/")
    public String home(Authentication autenticazione) {
        if (haRuolo(autenticazione, "ROLE_GESTORE")) {
            return "redirect:/aule";
        }
        if (haRuolo(autenticazione, "ROLE_AMMINISTRATORE")) {
            return "redirect:/utenti";
        }

        // Studente: prima pagina del suo ruolo, la ricerca delle aule (MU_3)
        return "redirect:/prenotazioni/cerca";
    }

    private boolean haRuolo(Authentication autenticazione, String ruolo) {
        return autenticazione.getAuthorities().stream()
                .anyMatch(autorita -> autorita.getAuthority().equals(ruolo));
    }
}