package it.unisa.studydesk.prenotazioni;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controller della pagina Cerca aule (MU_3): riceve data e fascia oraria,
 * chiede le aule a PrenotazioneService e le passa alla pagina.
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Controller
public class CercaAuleControl {

    private final PrenotazioneService prenotazioneService;

    public CercaAuleControl(PrenotazioneService prenotazioneService) {
        this.prenotazioneService = prenotazioneService;
    }

    /**
     * GET /prenotazioni/cerca
     * - senza parametri: mostra solo il modulo di ricerca vuoto;
     * - con ?data=...&oraInizio=...&oraFine=...: mostra anche le aule trovate.
     */
    @GetMapping("/prenotazioni/cerca")
    public String cercaAule(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime oraInizio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime oraFine,
            Model model) {

        // Rimette nel modulo i valori scritti dallo studente
        model.addAttribute("data", data);
        model.addAttribute("oraInizio", oraInizio);
        model.addAttribute("oraFine", oraFine);

        // Prima apertura della pagina: lo studente non ha ancora cercato
        boolean primaApertura = data == null && oraInizio == null && oraFine == null;
        if (primaApertura) {
            return "prenotazioni/cerca";
        }

        try {
            List<AulaDisponibile> aule = prenotazioneService.cercaAuleDisponibili(data, oraInizio, oraFine);
            model.addAttribute("aule", aule);
        } catch (PrenotazioneNonValidaException e) {
            // Dati non validi: la pagina mostra il messaggio sopra il modulo
            model.addAttribute("errore", e.getMessage());
        }

        return "prenotazioni/cerca";
    }
}
