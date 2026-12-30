package it.unisa.studydesk.prenotazioni;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.dao.DataAccessException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller della pagina Prenota postazione (MU_4) e della conferma (UC_GP_1).
 *
 * <p>Percorso dello studente:</p>
 * <ol>
 *   <li>GET  /prenotazioni/aule/5?data=...&amp;oraInizio=...&amp;oraFine=...  → piantina;</li>
 *   <li>GET  stessa pagina con &amp;idPostazione=... → la postazione cliccata compare nel riepilogo;</li>
 *   <li>POST /prenotazioni/conferma → prenotazione; se riesce si va a Le mie prenotazioni (MU_5),
 *       altrimenti si torna alla piantina aggiornata con il messaggio.</li>
 * </ol>
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Controller
public class PrenotazioneControl {

    private final PrenotazioneService prenotazioneService;

    public PrenotazioneControl(PrenotazioneService prenotazioneService) {
        this.prenotazioneService = prenotazioneService;
    }

    /** UC_GP_1, passi 1-2: piantina dell'aula e riepilogo della selezione. */
    @GetMapping("/prenotazioni/aule/{idAula}")
    public String mostraPiantina(
            @PathVariable int idAula,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime oraInizio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime oraFine,
            @RequestParam(required = false) Integer idPostazione,
            Model model) {

        model.addAttribute("data", data);
        model.addAttribute("oraInizio", oraInizio);
        model.addAttribute("oraFine", oraFine);
        model.addAttribute("durata", testoDurata(oraInizio, oraFine));

        try {
            PiantinaAula piantina = prenotazioneService.getPiantina(idAula, data, oraInizio, oraFine);
            model.addAttribute("piantina", piantina);

            // La postazione cliccata dallo studente, solo se è davvero libera
            model.addAttribute("postazioneScelta", piantina.postazioneLibera(idPostazione));

        } catch (PrenotazioneNonValidaException e) {
            // Es. aula inesistente o data passata: la pagina mostra solo il messaggio.
            // Non si usa "errore" perché quel nome è già usato dal messaggio della conferma.
            model.addAttribute("erroreRichiesta", e.getMessage());
        }

        return "prenotazioni/piantina";
    }

    /** UC_GP_1, passi 3-6: clic su "Conferma prenotazione". */
    @PostMapping("/prenotazioni/conferma")
    public String confermaPrenotazione(
            @RequestParam int idAula,
            @RequestParam(required = false) Integer idPostazione,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime oraInizio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime oraFine,
            Authentication autenticazione,
            RedirectAttributes redirectAttributes) {

        if (idPostazione == null) {
            redirectAttributes.addFlashAttribute("errore", "Seleziona una postazione libera.");

        } else {
            try {
                // autenticazione.getName() è l'e-mail con cui lo studente ha fatto login
                prenotazioneService.prenota(autenticazione.getName(), idPostazione, data, oraInizio, oraFine);

                // Passo 6: conferma, poi la prenotazione si mostra in "Le mie prenotazioni" (MU_5)
                redirectAttributes.addFlashAttribute("successo", "La prenotazione è stata effettuata.");
                return "redirect:/prenotazioni/mie";

            } catch (PrenotazioneNonValidaException e) {
                // Flussi 4.a e 4.b (e le altre verifiche): messaggio della verifica che non è passata
                redirectAttributes.addFlashAttribute("errore", e.getMessage());

            } catch (DataAccessException e) {
                // Flusso di errore 5.a: il database non ha salvato la prenotazione
                redirectAttributes.addFlashAttribute("errore",
                        "Non è stato possibile salvare la prenotazione. Riprova più tardi.");
            }
        }

        // In caso di errore si torna alla piantina, che viene ricaricata e quindi è aggiornata (flusso 4.a2).
        // I valori sotto diventano l'indirizzo: /prenotazioni/aule/5?data=...&oraInizio=...&oraFine=...
        redirectAttributes.addAttribute("idAula", idAula);
        redirectAttributes.addAttribute("data", data.toString());
        redirectAttributes.addAttribute("oraInizio", oraInizio.toString());
        redirectAttributes.addAttribute("oraFine", oraFine.toString());
        return "redirect:/prenotazioni/aule/{idAula}";
    }

    /** Durata della fascia da mostrare nel riepilogo, es. "4 ore" oppure "2 ore e 30 minuti". */
    private String testoDurata(LocalTime oraInizio, LocalTime oraFine) {
        if (oraInizio == null || oraFine == null || !oraFine.isAfter(oraInizio)) {
            return "";
        }
        long minuti = Duration.between(oraInizio, oraFine).toMinutes();
        long ore = minuti / 60;
        long resto = minuti % 60;

        String testo = "";
        if (ore > 0) {
            testo = (ore == 1) ? "1 ora" : ore + " ore";
        }
        if (resto > 0) {
            testo = testo.isEmpty() ? resto + " minuti" : testo + " e " + resto + " minuti";
        }
        return testo;
    }
}
