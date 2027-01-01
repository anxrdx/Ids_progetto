package it.unisa.studydesk.aule;

import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import it.unisa.studydesk.model.Aula;

/**
 * Controller della pagina Gestione aule (MU_6): elenco, aggiunta, modifica ed eliminazione
 * delle aule (RF_GA_1). Usa soltanto AulaService, la facade del sottosistema.
 *
 * <p>Proprietaria: Giulia Nazzecone. RF_GA_1: Andrea Zottoli.</p>
 */
@Controller
public class GestioneAuleControl {

    private static final String ELENCO = "aule/gestione";
    private static final String FORM = "aule/form-aula";

    private final AulaService aulaService;

    public GestioneAuleControl(AulaService aulaService) {
        this.aulaService = aulaService;
    }

    /** Tabella delle aule con nome, edificio, piano, postazioni, orario e stato di oggi. */
    @GetMapping("/aule")
    public String gestioneAule(Model model) {
        model.addAttribute("aule", aulaService.getElencoAule());
        return ELENCO;
    }

    /** Pulsante "Aggiungi aula": form vuoto. */
    @GetMapping("/aule/nuova")
    public String nuovaAula(Model model) {
        model.addAttribute("modifica", false);
        return FORM;
    }

    /** Salvataggio di una nuova aula con le sue postazioni. */
    @PostMapping("/aule/nuova")
    public String aggiungiAula(@RequestParam(defaultValue = "") String nome,
                               @RequestParam(defaultValue = "") String edificio,
                               @RequestParam(defaultValue = "") String piano,
                               @RequestParam(defaultValue = "") String orarioApertura,
                               @RequestParam(defaultValue = "") String orarioChiusura,
                               @RequestParam(defaultValue = "") String numeroPostazioni,
                               Model model, RedirectAttributes redirectAttributes) {
        try {
            aulaService.aggiungiAula(nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);
        } catch (AulaNonValidaException e) {
            return mostraErrore(model, null, e.getMessage(), e.getCampo(),
                    nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);
        } catch (DataAccessException e) {
            return mostraErrore(model, null, "Non è stato possibile salvare l'aula. Riprova più tardi.", null,
                    nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);
        }
        redirectAttributes.addFlashAttribute("successo", "L'aula è stata aggiunta.");
        return "redirect:/aule";
    }

    /** Pulsante "Modifica": form con i dati attuali dell'aula. */
    @GetMapping("/aule/{idAula}/modifica")
    public String modificaAula(@PathVariable int idAula, Model model, RedirectAttributes redirectAttributes) {
        Optional<Aula> trovata = aulaService.getAula(idAula);
        if (trovata.isEmpty()) {
            redirectAttributes.addFlashAttribute("errore", "L'aula selezionata non esiste.");
            return "redirect:/aule";
        }
        Aula aula = trovata.get();
        riempiForm(model, idAula, aula.getNome(), aula.getEdificio(), aula.getPiano(),
                aula.getOrarioApertura().toString(), aula.getOrarioChiusura().toString(),
                String.valueOf(aula.getNumeroPostazioni()));
        return FORM;
    }

    /** Salvataggio delle modifiche a un'aula. */
    @PostMapping("/aule/{idAula}/modifica")
    public String salvaModifiche(@PathVariable int idAula,
                                 @RequestParam(defaultValue = "") String nome,
                                 @RequestParam(defaultValue = "") String edificio,
                                 @RequestParam(defaultValue = "") String piano,
                                 @RequestParam(defaultValue = "") String orarioApertura,
                                 @RequestParam(defaultValue = "") String orarioChiusura,
                                 @RequestParam(defaultValue = "") String numeroPostazioni,
                                 Model model, RedirectAttributes redirectAttributes) {
        try {
            aulaService.modificaAula(idAula, nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);
        } catch (AulaNonValidaException e) {
            return mostraErrore(model, idAula, e.getMessage(), e.getCampo(),
                    nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);
        } catch (DataAccessException e) {
            // Per esempio una prenotazione arrivata su una postazione da eliminare: il vincolo del database la protegge
            return mostraErrore(model, idAula, "Non è stato possibile salvare le modifiche. Riprova più tardi.", null,
                    nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);
        }
        redirectAttributes.addFlashAttribute("successo", "Le modifiche all'aula sono state salvate.");
        return "redirect:/aule";
    }

    /** Pulsante "Elimina", dopo la conferma nel browser. */
    @PostMapping("/aule/{idAula}/elimina")
    public String eliminaAula(@PathVariable int idAula, RedirectAttributes redirectAttributes) {
        try {
            aulaService.eliminaAula(idAula);
            redirectAttributes.addFlashAttribute("successo", "L'aula è stata eliminata.");
        } catch (AulaNonValidaException e) {
            redirectAttributes.addFlashAttribute("errore", e.getMessage());
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("errore", "Non è stato possibile eliminare l'aula. Riprova più tardi.");
        }
        return "redirect:/aule";
    }

    /** Mostra di nuovo il form con il messaggio e i dati inseriti, senza perderli (RNF_U_3). */
    private String mostraErrore(Model model, Integer idAula, String messaggio, String campo,
                                String nome, String edificio, String piano,
                                String orarioApertura, String orarioChiusura, String numeroPostazioni) {
        model.addAttribute("errore", messaggio);
        model.addAttribute("campoErrato", campo);
        riempiForm(model, idAula, nome, edificio, piano, orarioApertura, orarioChiusura, numeroPostazioni);
        return FORM;
    }

    /** idAula null: aggiunta di un'aula; altrimenti modifica dell'aula indicata. */
    private void riempiForm(Model model, Integer idAula, String nome, String edificio, String piano,
                            String orarioApertura, String orarioChiusura, String numeroPostazioni) {
        model.addAttribute("modifica", idAula != null);
        model.addAttribute("idAula", idAula);
        model.addAttribute("nome", nome);
        model.addAttribute("edificio", edificio);
        model.addAttribute("piano", piano);
        model.addAttribute("orarioApertura", orarioApertura);
        model.addAttribute("orarioChiusura", orarioChiusura);
        model.addAttribute("numeroPostazioni", numeroPostazioni);
    }
}