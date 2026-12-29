package it.unisa.studydesk.utenti;

import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller della pagina Gestione utenti (MU_8) e del form di creazione di un Gestore (RF_GS_3).
 * Tutte le operazioni passano da UtenteService.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Controller
public class GestioneUtentiControl {

    private static final String VISTA_ELENCO = "utenti/gestione";
    private static final String VISTA_NUOVO_GESTORE = "utenti/nuovo-gestore";
    private static final String MESSAGGIO_ERRORE_SALVATAGGIO =
            "Non è stato possibile completare l'operazione. Riprova più tardi.";

    private final UtenteService utenteService;

    public GestioneUtentiControl(UtenteService utenteService) {
        this.utenteService = utenteService;
    }

    /** Elenco degli utenti, eventualmente filtrato per matricola o cognome. */
    @GetMapping("/utenti")
    public String gestioneUtenti(@RequestParam(defaultValue = "") String ricerca, Model model) {
        model.addAttribute("utenti", utenteService.elencoUtenti(ricerca));
        model.addAttribute("ricerca", ricerca);
        model.addAttribute("sogliaNoShow", utenteService.getSogliaNoShow());
        return VISTA_ELENCO;
    }

    @PostMapping("/utenti/{idUtente}/sblocca")
    public String sblocca(@PathVariable Integer idUtente, RedirectAttributes redirectAttributes) {
        try {
            utenteService.sbloccaStudente(idUtente);
            redirectAttributes.addFlashAttribute("successo", "Lo studente è stato sbloccato.");
        } catch (OperazioneUtenteNonValidaException e) {
            redirectAttributes.addFlashAttribute("errore", e.getMessage());
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("errore", MESSAGGIO_ERRORE_SALVATAGGIO);
        }
        return "redirect:/utenti";
    }

    @PostMapping("/utenti/{idUtente}/disattiva")
    public String disattiva(@PathVariable Integer idUtente, Authentication autenticazione,
                            RedirectAttributes redirectAttributes) {
        try {
            utenteService.disattivaAccount(idUtente, autenticazione.getName());
            redirectAttributes.addFlashAttribute("successo", "L'account è stato disattivato.");
        } catch (OperazioneUtenteNonValidaException e) {
            redirectAttributes.addFlashAttribute("errore", e.getMessage());
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("errore", MESSAGGIO_ERRORE_SALVATAGGIO);
        }
        return "redirect:/utenti";
    }

    @GetMapping("/utenti/nuovo-gestore")
    public String nuovoGestore() {
        return VISTA_NUOVO_GESTORE;
    }

    @PostMapping("/utenti/nuovo-gestore")
    public String creaGestore(@RequestParam(defaultValue = "") String nome,
                              @RequestParam(defaultValue = "") String cognome,
                              @RequestParam(defaultValue = "") String email,
                              @RequestParam(defaultValue = "") String password,
                              Model model, RedirectAttributes redirectAttributes) {
        try {
            utenteService.creaGestore(nome, cognome, email, password);
        } catch (OperazioneUtenteNonValidaException e) {
            return mostraErrore(model, e.getMessage(), e.getCampo(), nome, cognome, email);
        } catch (DataAccessException e) {
            return mostraErrore(model, MESSAGGIO_ERRORE_SALVATAGGIO, null, nome, cognome, email);
        }
        redirectAttributes.addFlashAttribute("successo", "L'account del gestore è stato creato.");
        return "redirect:/utenti";
    }

    /** Mostra l'errore senza perdere i dati inseriti (RNF_U_3); la password non viene rimostrata. */
    private String mostraErrore(Model model, String messaggio, String campo,
                                String nome, String cognome, String email) {
        model.addAttribute("errore", messaggio);
        model.addAttribute("campoErrato", campo);
        model.addAttribute("nome", nome);
        model.addAttribute("cognome", cognome);
        model.addAttribute("email", email);
        return VISTA_NUOVO_GESTORE;
    }
}