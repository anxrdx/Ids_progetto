package it.unisa.studydesk.regole;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import it.unisa.studydesk.model.RegoleSistema;

/**
 * Controller della pagina Impostazioni di sistema (MU_9), unico control di UC_GS_1.
 * Mostra i valori attuali delle regole e invia le modifiche a RegoleSistemaService,
 * che esegue le verifiche e il salvataggio.
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Controller
public class ImpostazioniSistemaControl {

    private static final String VISTA = "regole/impostazioni";

    private final RegoleSistemaService regoleSistemaService;

    public ImpostazioniSistemaControl(RegoleSistemaService regoleSistemaService) {
        this.regoleSistemaService = regoleSistemaService;
    }

    /** UC_GS_1, passi 1-2: il form con i valori attuali. Anche "Annulla" (3.a) riporta qui. */
    @GetMapping("/regole")
    public String impostazioniSistema(Model model) {
        RegoleSistema regole = regoleSistemaService.getRegole();
        model.addAttribute("durataMassima", String.valueOf(regole.getDurataMassima()));
        model.addAttribute("tempoCheckIn", String.valueOf(regole.getTempoCheckIn()));
        model.addAttribute("numeroNoShowBlocco", String.valueOf(regole.getNumeroNoShowBlocco()));
        model.addAttribute("durataBlocco", String.valueOf(regole.getDurataBlocco()));
        return VISTA;
    }

    /** UC_GS_1, passi 3-6: clic su "Salva modifiche". */
    @PostMapping("/regole")
    public String salvaModifiche(@RequestParam(defaultValue = "") String durataMassima,
                                 @RequestParam(defaultValue = "") String tempoCheckIn,
                                 @RequestParam(defaultValue = "") String numeroNoShowBlocco,
                                 @RequestParam(defaultValue = "") String durataBlocco,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        try {
            regoleSistemaService.modificaRegole(durataMassima, tempoCheckIn, numeroNoShowBlocco, durataBlocco);
        } catch (RegoleNonValideException e) {
            // Flussi 4.a-4.d: messaggio e campo da evidenziare, senza perdere i valori inseriti (RNF_U_3)
            return mostraErrore(model, e.getMessage(), e.getCampo(),
                    durataMassima, tempoCheckIn, numeroNoShowBlocco, durataBlocco);
        } catch (DataAccessException e) {
            // Flusso di errore 5.a: salvataggio non riuscito (UCBC_5)
            return mostraErrore(model, "Non è stato possibile salvare le modifiche. Riprova più tardi.", null,
                    durataMassima, tempoCheckIn, numeroNoShowBlocco, durataBlocco);
        }

        // Passo 6: messaggio di conferma e form con i valori aggiornati
        redirectAttributes.addFlashAttribute("successo", "Le modifiche sono state salvate.");
        return "redirect:/regole";
    }

    private String mostraErrore(Model model, String messaggio, String campo,
                                String durataMassima, String tempoCheckIn,
                                String numeroNoShowBlocco, String durataBlocco) {
        model.addAttribute("errore", messaggio);
        model.addAttribute("campoErrato", campo);
        model.addAttribute("durataMassima", durataMassima);
        model.addAttribute("tempoCheckIn", tempoCheckIn);
        model.addAttribute("numeroNoShowBlocco", numeroNoShowBlocco);
        model.addAttribute("durataBlocco", durataBlocco);
        return VISTA;
    }
}