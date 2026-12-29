
package it.unisa.studydesk.aule;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.Chiusura;

@Controller
public class ChiusuraAulaControl {

    private final AulaService aulaService;
    private final ChiusuraService chiusuraService;

    public ChiusuraAulaControl(AulaService aulaService,
                               ChiusuraService chiusuraService) {
        this.aulaService = aulaService;
        this.chiusuraService = chiusuraService;
    }

    @GetMapping("/aule/chiusure")
    public String mostraPagina(Model model) {
        preparaPagina(model);
        return "aule/chiudi";
    }

    @PostMapping("/aule/chiusure/anteprima")
    public String anteprima(
            @RequestParam(required = false) Integer idAula,
            @RequestParam(required = false) LocalDate data,
            @RequestParam(required = false) String motivo,
            Model model) {

        preparaPagina(model);
        model.addAttribute("idAulaSelezionata", idAula);
        model.addAttribute("dataSelezionata", data);
        model.addAttribute("motivoSelezionato", motivo);

        try {
            validaMotivo(motivo);
            int numeroPrenotazioni =
                    chiusuraService.contaPrenotazioniAttive(idAula, data);

            model.addAttribute("numeroPrenotazioni", numeroPrenotazioni);
            model.addAttribute("mostraConferma", true);

        } catch (IllegalArgumentException e) {
            model.addAttribute("errore", e.getMessage());
        }

        return "aule/chiudi";
    }

    @PostMapping("/aule/chiusure/conferma")
    public String conferma(
            @RequestParam Integer idAula,
            @RequestParam LocalDate data,
            @RequestParam String motivo,
            RedirectAttributes redirectAttributes) {

        try {
            int annullate = chiusuraService.chiudiAula(idAula, data, motivo);

            redirectAttributes.addFlashAttribute(
                    "successo",
                    "Chiusura registrata correttamente. Prenotazioni annullate: "
                            + annullate + ".");

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errore", e.getMessage());
        }

        return "redirect:/aule/chiusure";
    }

    private void preparaPagina(Model model) {
        List<Aula> aule = aulaService.getAule();
        List<Chiusura> chiusure = chiusuraService.getChiusureProgrammate();

        model.addAttribute("aule", aule);
        model.addAttribute("chiusure", chiusure);

        if (!model.containsAttribute("mostraConferma")) {
            model.addAttribute("mostraConferma", false);
        }
    }

    private void validaMotivo(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException(
                    "Il motivo della chiusura è obbligatorio.");
        }

        if (motivo.length() > 255) {
            throw new IllegalArgumentException(
                    "Il motivo non può superare 255 caratteri.");
        }
    }
}
