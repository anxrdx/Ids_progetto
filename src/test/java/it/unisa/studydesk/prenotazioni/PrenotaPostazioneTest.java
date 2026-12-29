package it.unisa.studydesk.prenotazioni;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;
import org.springframework.test.util.ReflectionTestUtils;

import it.unisa.studydesk.aule.AulaService;
import it.unisa.studydesk.config.TestClockConfig;
import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.dao.StudenteDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.Postazione;
import it.unisa.studydesk.model.Prenotazione;
import it.unisa.studydesk.model.StatoPrenotazione;
import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;
import it.unisa.studydesk.regole.RegoleSistemaService;

/**
 * Test di unità della prenotazione di una postazione (PrenotazioneService.prenota, UC_GP_1)
 * e della piantina (PrenotazioneService.getPiantina, MU_4).
 *
 * <p>Le 6 verifiche sono quelle vere; DAO, AulaService e RegoleSistemaService sono mock.
 * "Adesso" è il 16/11/2026 alle 09:00 (TestClockConfig). I dati seguono i test case
 * TC_GP_1, TC_GP_2 e TC_GP_3 del TCS.</p>
 */
@ExtendWith(MockitoExtension.class)
class PrenotaPostazioneTest {

    private static final String EMAIL_MARIO = "m.rossi@studenti.unisa.it";
    private static final LocalDate MERCOLEDI_18 = LocalDate.of(2026, 11, 18);
    private static final LocalTime ORE_9 = LocalTime.of(9, 0);
    private static final LocalTime ORE_12 = LocalTime.of(12, 0);

    @Mock
    private PrenotazioneDAO prenotazioneDAO;

    @Mock
    private StudenteDAO studenteDAO;

    @Mock
    private AulaService aulaService;

    @Mock
    private RegoleSistemaService regoleSistemaService;

    private PrenotazioneService prenotazioneService;

    private Aula falcone;
    private Postazione postazione09;
    private Studente mario;

    @BeforeEach
    void preparaDati() {
        // Le 6 verifiche vere, nell'ordine dell'ODD
        VerificaDatiRichiesta verificaDati = new VerificaDatiRichiesta(TestClockConfig.CLOCK_FISSO);
        VerificaDurataMassima verificaDurata = new VerificaDurataMassima(regoleSistemaService);
        List<VerificaPrenotazione> verifiche = List.of(
                new VerificaStudenteAttivo(),
                verificaDati,
                verificaDurata,
                new VerificaAulaAperta(aulaService),
                new VerificaPostazioneLibera(prenotazioneDAO),
                new VerificaSovrapposizione(prenotazioneDAO));

        prenotazioneService = new PrenotazioneService(prenotazioneDAO, studenteDAO, aulaService,
                regoleSistemaService, verifiche, verificaDati, verificaDurata);

        // Dati del dataset di riferimento: Aula Falcone e Borsellino, Postazione 09, Mario Rossi
        falcone = new Aula("Aula Studio Falcone e Borsellino", "D2", "1",
                LocalTime.of(8, 30), LocalTime.of(19, 30), 20);
        ReflectionTestUtils.setField(falcone, "idAula", 1);

        postazione09 = new Postazione(falcone, 9);
        ReflectionTestUtils.setField(postazione09, "idPostazione", 9);

        mario = new Studente("Mario", "Rossi", "0512105432", EMAIL_MARIO, "hash");
        ReflectionTestUtils.setField(mario, "idUtente", 3);
    }

    /** Lock su postazione e studente: servono a tutti i test di prenota. */
    private void postazioneEStudenteEsistono() {
        when(aulaService.getPostazionePerPrenotazione(9)).thenReturn(Optional.of(postazione09));
        when(studenteDAO.findByEmailPerAggiornamento(EMAIL_MARIO)).thenReturn(Optional.of(mario));
    }

    @Test
    void prenotazioneRiuscitaVieneSalvataInAttesaDiCheckIn() {
        // TC_GP_3: Postazione 09 libera, Mario senza altre prenotazioni
        postazioneEStudenteEsistono();
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.isChiusa(1, MERCOLEDI_18)).thenReturn(false);
        when(prenotazioneDAO.esisteSovrapposizionePostazione(9, MERCOLEDI_18, ORE_9, ORE_12, StatoPrenotazione.ATTIVE))
                .thenReturn(false);
        when(prenotazioneDAO.trovaSovrapposteStudente(3, MERCOLEDI_18, ORE_9, ORE_12, StatoPrenotazione.ATTIVE))
                .thenReturn(List.of());
        when(regoleSistemaService.getTempoCheckIn()).thenReturn(15);
        // save restituisce la stessa prenotazione che riceve
        when(prenotazioneDAO.save(any(Prenotazione.class))).thenAnswer(invocazione -> invocazione.getArgument(0));

        Prenotazione salvata = prenotazioneService.prenota(EMAIL_MARIO, 9, MERCOLEDI_18, ORE_9, ORE_12);

        assertEquals(StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, salvata.getStato());
        assertEquals(9, salvata.getPostazione().getNumero());
        assertEquals(mario, salvata.getStudente());
        // Termine per il check-in: 09:00 + 15 minuti
        assertEquals(LocalDateTime.of(2026, 11, 18, 9, 15), salvata.getScadenzaCheckIn());
    }

    @Test
    void postazioneAppenaPrenotataDaAltriVieneRifiutata() {
        // TC_GP_1: Sara ha prenotato la Postazione 09 prima della conferma di Mario
        postazioneEStudenteEsistono();
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.isChiusa(1, MERCOLEDI_18)).thenReturn(false);
        when(prenotazioneDAO.esisteSovrapposizionePostazione(9, MERCOLEDI_18, ORE_9, ORE_12, StatoPrenotazione.ATTIVE))
                .thenReturn(true);

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.prenota(EMAIL_MARIO, 9, MERCOLEDI_18, ORE_9, ORE_12));

        assertEquals(VerificaPostazioneLibera.MESSAGGIO, errore.getMessage());
        verify(prenotazioneDAO, never()).save(any());
    }

    @Test
    void prenotazioneSovrappostaMostraQuellaEsistente() {
        // TC_GP_2: Mario ha già la Postazione 14 dell'Aula Informatica il 19/11 dalle 14 alle 18
        LocalDate giovedi19 = LocalDate.of(2026, 11, 19);
        LocalTime ore15 = LocalTime.of(15, 0);
        LocalTime ore17 = LocalTime.of(17, 0);

        Aula informatica = new Aula("Aula Studio Informatica", "F2", "2",
                LocalTime.of(8, 30), LocalTime.of(20, 0), 30);
        Postazione postazione14 = new Postazione(informatica, 14);
        Prenotazione esistente = new Prenotazione(mario, postazione14, giovedi19,
                LocalTime.of(14, 0), LocalTime.of(18, 0), LocalDateTime.of(2026, 11, 19, 14, 15));

        postazioneEStudenteEsistono();
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.isChiusa(1, giovedi19)).thenReturn(false);
        when(prenotazioneDAO.esisteSovrapposizionePostazione(9, giovedi19, ore15, ore17, StatoPrenotazione.ATTIVE))
                .thenReturn(false);
        when(prenotazioneDAO.trovaSovrapposteStudente(3, giovedi19, ore15, ore17, StatoPrenotazione.ATTIVE))
                .thenReturn(List.of(esistente));

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.prenota(EMAIL_MARIO, 9, giovedi19, ore15, ore17));

        assertEquals("Hai già una prenotazione nella stessa fascia oraria: "
                + "Aula Studio Informatica, Postazione 14, 19/11/2026, 14:00–18:00.", errore.getMessage());
        verify(prenotazioneDAO, never()).save(any());
    }

    @Test
    void studenteBloccatoNonPuoPrenotare() {
        // Entry condition di UC_GP_1: lo studente non deve essere bloccato
        mario.setStato(StatoUtente.BLOCCATO);
        mario.setFineBlocco(LocalDateTime.of(2026, 11, 20, 23, 59));
        postazioneEStudenteEsistono();

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.prenota(EMAIL_MARIO, 9, MERCOLEDI_18, ORE_9, ORE_12));

        assertEquals("Il tuo account è bloccato fino al 20/11/2026 alle 23:59: per ora non puoi prenotare.",
                errore.getMessage());
        verify(prenotazioneDAO, never()).save(any());
    }

    @Test
    void aulaChiusaNonSiPuoPrenotare() {
        // Il Gestore ha chiuso l'aula mentre Mario stava prenotando (RF_GA_4)
        postazioneEStudenteEsistono();
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.isChiusa(1, MERCOLEDI_18)).thenReturn(true);

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.prenota(EMAIL_MARIO, 9, MERCOLEDI_18, ORE_9, ORE_12));

        assertEquals("L'aula Aula Studio Falcone e Borsellino è chiusa il 18/11/2026.", errore.getMessage());
        verify(prenotazioneDAO, never()).save(any());
    }

    @Test
    void fasciaFuoriDallOrarioDellAulaVieneRifiutata() {
        // L'aula chiude alle 19:30: dalle 18:00 alle 20:00 non si può
        postazioneEStudenteEsistono();
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.isChiusa(1, MERCOLEDI_18)).thenReturn(false);

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.prenota(EMAIL_MARIO, 9, MERCOLEDI_18, LocalTime.of(18, 0), LocalTime.of(20, 0)));

        assertTrue(errore.getMessage().startsWith("L'aula Aula Studio Falcone e Borsellino è aperta dalle 08:30 alle 19:30"));
    }

    @Test
    void piantinaSegnaLePostazioniOccupate() {
        Postazione postazione01 = new Postazione(falcone, 1);
        ReflectionTestUtils.setField(postazione01, "idPostazione", 1);

        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.getAula(1)).thenReturn(Optional.of(falcone));
        when(aulaService.isChiusa(1, MERCOLEDI_18)).thenReturn(false);
        when(prenotazioneDAO.trovaPostazioniOccupate(1, MERCOLEDI_18, ORE_9, ORE_12, StatoPrenotazione.ATTIVE))
                .thenReturn(List.of(9));   // la 09 è occupata
        when(aulaService.getPostazioni(1)).thenReturn(List.of(postazione01, postazione09));
        when(regoleSistemaService.getTempoCheckIn()).thenReturn(15);

        PiantinaAula piantina = prenotazioneService.getPiantina(1, MERCOLEDI_18, ORE_9, ORE_12);

        assertEquals(2, piantina.postiTotali());
        assertEquals(1, piantina.postiLiberi());
        assertTrue(piantina.postazioni().get(0).libera());     // Postazione 01
        assertFalse(piantina.postazioni().get(1).libera());    // Postazione 09
        assertEquals("09", piantina.postazioni().get(1).numeroDueCifre());
        // Una postazione occupata non può essere selezionata
        assertNull(piantina.postazioneLibera(9));
        assertEquals(15, piantina.minutiCheckIn());
    }

    @Test
    void leVerificheSonoOrdinateComeNellOdd() {
        // Spring ordina la lista con @Order: qui si usa lo stesso ordinamento, partendo da una lista mescolata
        List<VerificaPrenotazione> verifiche = new ArrayList<>(List.of(
                new VerificaSovrapposizione(prenotazioneDAO),
                new VerificaAulaAperta(aulaService),
                new VerificaStudenteAttivo(),
                new VerificaPostazioneLibera(prenotazioneDAO),
                new VerificaDurataMassima(regoleSistemaService),
                new VerificaDatiRichiesta(TestClockConfig.CLOCK_FISSO)));

        AnnotationAwareOrderComparator.sort(verifiche);

        List<Class<?>> ordine = verifiche.stream().<Class<?>>map(Object::getClass).toList();
        assertEquals(List.of(
                VerificaStudenteAttivo.class,
                VerificaDatiRichiesta.class,
                VerificaDurataMassima.class,
                VerificaAulaAperta.class,
                VerificaPostazioneLibera.class,
                VerificaSovrapposizione.class), ordine);
    }
}
