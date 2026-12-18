package it.unisa.studydesk.autenticazione;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Mostra la pagina di login (MU_1) e la home dopo l'accesso.
 * La verifica delle credenziali è eseguita da Spring Security.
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
    public String home() {
        return "home";
    }
}
