package it.unisa.studydesk.aule;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.dao.DataAccessException;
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

        // In anteprima si mostra il conteggio delle prenotazioni; senza aula o data
        // non si può contare, quindi si segnala il campo mancante (RAD, 4.a).
        // Il motivo viene verificato dopo la conferma, come nel TCS (TC_GA_1).
        if (idAula == null) {
            model.addAttribute("errore", "Il campo “Aula” non è compilato.");
        } else if (data == null) {
            model.addAttribute("errore", "Il campo “Data” non è compilato.");
        } else {
            try {
                int numeroPrenotazioni =
                        chiusuraService.contaPrenotazioniAttive(idAula, data);

                model.addAttribute("numeroPrenotazioni", numeroPrenotazioni);
                model.addAttribute("mostraConferma", true);

            } catch (IllegalArgumentException e) {
                model.addAttribute("errore", e.getMessage());
            }
        }

        return "aule/chiudi";
    }

    @PostMapping("/aule/chiusure/conferma")
    public String conferma(
            @RequestParam(required = false) Integer idAula,
            @RequestParam(required = false) LocalDate data,
            @RequestParam(required = false) String motivo,
            RedirectAttributes redirectAttributes) {

        try {
            chiusuraService.chiudiAula(idAula, data, motivo);

            redirectAttributes.addFlashAttribute(
                    "successo",
                    "La chiusura è stata registrata.");

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errore", e.getMessage());
            // Il form viene ripresentato con i dati inseriti (RAD 4.a2, RNF_U_3)
            redirectAttributes.addFlashAttribute("idAulaSelezionata", idAula);
            redirectAttributes.addFlashAttribute("dataSelezionata", data);
            redirectAttributes.addFlashAttribute("motivoSelezionato", motivo);
        } catch (DataAccessException e) {
        // Errore nel salvataggio (RAD UC_GA_1, flusso 5.a): la transazione viene annullata
        redirectAttributes.addFlashAttribute("errore",
                "Non è stato possibile registrare la chiusura. Riprova più tardi.");
        redirectAttributes.addFlashAttribute("idAulaSelezionata", idAula);
        redirectAttributes.addFlashAttribute("dataSelezionata", data);
        redirectAttributes.addFlashAttribute("motivoSelezionato", motivo);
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
}