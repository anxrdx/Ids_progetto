package it.unisa.studydesk.registrazione;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controller della pagina Registrazione (MU_2): riceve i dati dell'ospite e li passa a
 * RegistrazioneService (RF_GS_1). Dopo la registrazione l'utente torna al login.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Controller
public class RegistrazioneControl {

    private static final String VISTA = "registrazione/registrazione";

    private final RegistrazioneService registrazioneService;

    public RegistrazioneControl(RegistrazioneService registrazioneService) {
        this.registrazioneService = registrazioneService;
    }

    @GetMapping("/registrazione")
    public String registrazione() {
        return VISTA;
    }

    @PostMapping("/registrazione")
    public String registra(@RequestParam(defaultValue = "") String nome,
                           @RequestParam(defaultValue = "") String cognome,
                           @RequestParam(defaultValue = "") String matricola,
                           @RequestParam(defaultValue = "") String email,
                           @RequestParam(defaultValue = "") String password,
                           @RequestParam(defaultValue = "") String confermaPassword,
                           Model model) {
        try {
            registrazioneService.registraStudente(nome, cognome, matricola, email, password, confermaPassword);
        } catch (RegistrazioneNonValidaException e) {
            return mostraErrore(model, e.getMessage(), e.getCampo(), nome, cognome, matricola, email);
        } catch (DataIntegrityViolationException e) {
            // Due registrazioni simultanee con gli stessi dati: lo impediscono i vincoli UNIQUE (SDD)
            return mostraErrore(model, "Esiste già un account con questa e-mail o matricola.", "email",
                    nome, cognome, matricola, email);
        } catch (DataAccessException e) {
            return mostraErrore(model, "Non è stato possibile completare la registrazione. Riprova più tardi.", null,
                    nome, cognome, matricola, email);
        }
        return "redirect:/login?registrato";
    }

    /** Mostra l'errore senza perdere i dati inseriti (RNF_U_3); le password non vengono rimostrate. */
    private String mostraErrore(Model model, String messaggio, String campo,
                                String nome, String cognome, String matricola, String email) {
        model.addAttribute("errore", messaggio);
        model.addAttribute("campoErrato", campo);
        model.addAttribute("nome", nome);
        model.addAttribute("cognome", cognome);
        model.addAttribute("matricola", matricola);
        model.addAttribute("email", email);
        return VISTA;
    }
}