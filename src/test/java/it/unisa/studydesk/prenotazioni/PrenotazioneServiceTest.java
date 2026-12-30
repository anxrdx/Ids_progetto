package it.unisa.studydesk.prenotazioni;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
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
 * Test di unità di PrenotazioneService (Test Plan, testing di unità): ricerca delle aule,
 * prenotazione (UC_GP_1, TC_GP_1–3 e le altre verifiche dell'ODD), piantina, Le mie prenotazioni,
 * disdetta e check-in.
 *
 * <p>Le 6 verifiche sono quelle vere; DAO, AulaService e RegoleSistemaService sono mock (Mockito).
 * "Adesso" è il 16/11/2026 alle 09:00 (TestClockConfig); i test del check-in usano un orologio
 * fissato vicino all'inizio della prenotazione, creato con serviceAlle(...).</p>
 */
@ExtendWith(MockitoExtension.class)
class PrenotazioneServiceTest {

    private static final String EMAIL_MARIO = "m.rossi@studenti.unisa.it";
    private static final LocalDate MERCOLEDI_18 = LocalDate.of(2026, 11, 18);
    private static final LocalTime ORE_9 = LocalTime.of(9, 0);
    private static final LocalTime ORE_12 = LocalTime.of(12, 0);
    private static final LocalTime ORE_13 = LocalTime.of(13, 0);

    @Mock
    private PrenotazioneDAO prenotazioneDAO;

    @Mock
    private StudenteDAO studenteDAO;

    @Mock
    private AulaService aulaService;

    @Mock
    private RegoleSistemaService regoleSistemaService;

    /** Service con "adesso" = 16/11/2026 09:00. */
    private PrenotazioneService prenotazioneService;

    private Aula falcone;
    private Postazione postazione09;
    private Studente mario;

    @BeforeEach
    void preparaDati() {
        prenotazioneService = serviceAlle(TestClockConfig.ADESSO);

        // Dati del dataset di riferimento: Aula Falcone e Borsellino, Postazione 09, Mario Rossi
        falcone = aula(1, "Aula Studio Falcone e Borsellino", "08:30", "19:30", 20);

        postazione09 = new Postazione(falcone, 9);
        ReflectionTestUtils.setField(postazione09, "idPostazione", 9);

        mario = new Studente("Mario", "Rossi", "0512105432", EMAIL_MARIO, "hash");
        ReflectionTestUtils.setField(mario, "idUtente", 3);
    }

    /** Il Service con le 6 verifiche vere e "adesso" fissato al giorno e all'ora indicati. */
    private PrenotazioneService serviceAlle(LocalDateTime adesso) {
        Clock clock = Clock.fixed(adesso.atZone(TestClockConfig.ZONA).toInstant(), TestClockConfig.ZONA);
        VerificaDatiRichiesta verificaDati = new VerificaDatiRichiesta(clock);
        VerificaDurataMassima verificaDurata = new VerificaDurataMassima(regoleSistemaService);
        List<VerificaPrenotazione> verifiche = List.of(
                new VerificaStudenteAttivo(),
                verificaDati,
                verificaDurata,
                new VerificaAulaAperta(aulaService),
                new VerificaPostazioneLibera(prenotazioneDAO),
                new VerificaSovrapposizione(prenotazioneDAO));
        return new PrenotazioneService(prenotazioneDAO, studenteDAO, aulaService, regoleSistemaService,
                verifiche, verificaDati, verificaDurata, clock);
    }

    /** Crea un'aula con id (l'id di solito lo assegna il database, qui lo impostiamo a mano). */
    private static Aula aula(int id, String nome, String apertura, String chiusura, int posti) {
        Aula aula = new Aula(nome, "D2", "1", LocalTime.parse(apertura), LocalTime.parse(chiusura), posti);
        ReflectionTestUtils.setField(aula, "idAula", id);
        return aula;
    }

    /** Lock su postazione e studente: servono a tutti i test di prenota. */
    private void postazioneEStudenteEsistono() {
        when(aulaService.getPostazionePerPrenotazione(9)).thenReturn(Optional.of(postazione09));
        when(studenteDAO.findByEmailPerAggiornamento(EMAIL_MARIO)).thenReturn(Optional.of(mario));
    }

    /** Prenotazione di Mario per la Postazione 09, con check-in entro 15 minuti dall'inizio. */
    private Prenotazione prenotazione(int id, LocalDate data, int oraInizio, int oraFine, StatoPrenotazione stato) {
        LocalTime inizio = LocalTime.of(oraInizio, 0);
        Prenotazione prenotazione = new Prenotazione(mario, postazione09, data, inizio, LocalTime.of(oraFine, 0),
                LocalDateTime.of(data, inizio).plusMinutes(15));
        prenotazione.setStato(stato);
        ReflectionTestUtils.setField(prenotazione, "idPrenotazione", id);
        return prenotazione;
    }

    // ---------------------------------------------------------------- Ricerca delle aule (MU_3)

    @Test
    void aulaApertaMostraIPostiLiberiSulTotale() {
        Aula falcone = aula(1, "Aula Studio Falcone e Borsellino", "08:30", "19:30", 20);
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.getAule()).thenReturn(List.of(falcone));
        when(aulaService.isChiusa(1, MERCOLEDI_18)).thenReturn(false);
        when(prenotazioneDAO.contaPostazioniOccupate(1, MERCOLEDI_18, ORE_9, ORE_13, StatoPrenotazione.ATTIVE))
                .thenReturn(7L);

        List<AulaDisponibile> aule = prenotazioneService.cercaAuleDisponibili(MERCOLEDI_18, ORE_9, ORE_13);

        assertEquals(1, aule.size());
        AulaDisponibile risultato = aule.get(0);
        assertEquals(13, risultato.postiLiberi());      // 20 posti - 7 occupati
        assertEquals(20, risultato.postiTotali());
        assertFalse(risultato.chiusa());
        assertTrue(risultato.prenotabile());
    }

    @Test
    void aulaChiusaCompareComeChiusaConZeroPosti() {
        Aula umanistica = aula(4, "Aula Studio Umanistica", "09:00", "17:00", 35);
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.getAule()).thenReturn(List.of(umanistica));
        when(aulaService.isChiusa(4, MERCOLEDI_18)).thenReturn(true);

        List<AulaDisponibile> aule = prenotazioneService.cercaAuleDisponibili(MERCOLEDI_18, ORE_9, ORE_13);

        AulaDisponibile risultato = aule.get(0);
        assertTrue(risultato.chiusa());
        assertEquals(0, risultato.postiLiberi());
        assertFalse(risultato.prenotabile());
        // Per un'aula chiusa non serve contare le prenotazioni
        verify(prenotazioneDAO, never()).contaPostazioniOccupate(anyInt(), any(), any(), any(), any());
    }

    @Test
    void aulaNonApertaNellaFasciaNonCompare() {
        // Ingegneria apre alle 10:00: per una ricerca dalle 09:00 non deve comparire
        Aula ingegneria = aula(5, "Aula Studio Ingegneria", "10:00", "19:00", 25);
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.getAule()).thenReturn(List.of(ingegneria));

        List<AulaDisponibile> aule = prenotazioneService.cercaAuleDisponibili(MERCOLEDI_18, ORE_9, ORE_13);

        assertTrue(aule.isEmpty());
    }

    @Test
    void oraDiFineNonSuccessivaVieneRifiutata() {
        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.cercaAuleDisponibili(MERCOLEDI_18, ORE_13, ORE_9));

        assertEquals("L'ora di fine deve essere successiva all'ora di inizio.", errore.getMessage());
    }

    @Test
    void dataGiaPassataVieneRifiutata() {
        LocalDate ieri = LocalDate.of(2026, 11, 15);

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.cercaAuleDisponibili(ieri, ORE_9, ORE_13));

        assertEquals("La data e l'ora di inizio non possono essere già passate.", errore.getMessage());
    }

    @Test
    void fasciaPiuLungaDellaDurataMassimaVieneRifiutata() {
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        LocalTime ore14 = LocalTime.of(14, 0);   // dalle 9 alle 14 = 5 ore

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.cercaAuleDisponibili(MERCOLEDI_18, ORE_9, ore14));

        assertEquals("La fascia oraria non può superare 4 ore.", errore.getMessage());
    }

    @Test
    void campiNonCompilatiVengonoRifiutati() {
        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.cercaAuleDisponibili(MERCOLEDI_18, null, ORE_13));

        assertEquals("Indica data, ora di inizio e ora di fine.", errore.getMessage());
    }

    // ---------------------------------------------------------------- Prenotazione (UC_GP_1) e piantina (MU_4)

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


    // ---------------------------------------------------------------- Le mie prenotazioni

    @Test
    void prenotazioniDiviseInCorsoProssimeEStorico() {
        // Adesso: 18/11/2026 alle 09:04
        PrenotazioneService service = serviceAlle(LocalDateTime.of(2026, 11, 18, 9, 4));
        Prenotazione domani = prenotazione(3, LocalDate.of(2026, 11, 19), 14, 18, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        Prenotazione oggi = prenotazione(2, MERCOLEDI_18, 9, 13, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        Prenotazione ieri = prenotazione(1, LocalDate.of(2026, 11, 17), 9, 12, StatoPrenotazione.SCADUTA);

        mario.setNumeroNoShow(1);
        when(studenteDAO.findByEmail(EMAIL_MARIO)).thenReturn(Optional.of(mario));
        // Il DAO le restituisce dalla più recente
        when(prenotazioneDAO.findByStudenteIdUtenteOrderByDataDescOraInizioDesc(3)).thenReturn(List.of(domani, oggi, ieri));
        when(regoleSistemaService.getNumeroNoShowBlocco()).thenReturn(3);
        when(regoleSistemaService.getDurataBlocco()).thenReturn(7);

        LeMiePrenotazioni pagina = service.getLeMiePrenotazioni(EMAIL_MARIO);

        assertEquals(2, pagina.inCorso().idPrenotazione());
        assertTrue(pagina.inCorso().checkInAperto());           // 09:04 è tra 09:00 e 09:15
        assertEquals(11, pagina.inCorso().minutiRimastiCheckIn()); // come nel mock-up MU_5
        assertEquals(1, pagina.prossime().size());
        assertEquals(3, pagina.prossime().get(0).idPrenotazione());
        assertTrue(pagina.prossime().get(0).disdicibile());
        assertFalse(pagina.prossime().get(0).checkInAperto());  // non è ancora iniziata
        assertEquals(1, pagina.storico().size());
        assertEquals("Scaduta", pagina.storico().get(0).statoTesto());
        assertEquals(1, pagina.numeroNoShow());
        assertEquals(3, pagina.sogliaNoShow());
        assertFalse(pagina.bloccato());
    }

    @Test
    void studenteBloccatoVedeLaFineDelBlocco() {
        PrenotazioneService service = serviceAlle(TestClockConfig.ADESSO);
        mario.setStato(StatoUtente.BLOCCATO);
        mario.setFineBlocco(LocalDateTime.of(2026, 11, 20, 23, 59));
        when(studenteDAO.findByEmail(EMAIL_MARIO)).thenReturn(Optional.of(mario));
        when(prenotazioneDAO.findByStudenteIdUtenteOrderByDataDescOraInizioDesc(3)).thenReturn(List.of());
        when(regoleSistemaService.getNumeroNoShowBlocco()).thenReturn(3);
        when(regoleSistemaService.getDurataBlocco()).thenReturn(7);

        LeMiePrenotazioni pagina = service.getLeMiePrenotazioni(EMAIL_MARIO);

        assertTrue(pagina.bloccato());
        assertEquals(LocalDateTime.of(2026, 11, 20, 23, 59), pagina.fineBlocco());
        assertNull(pagina.inCorso());
    }

    // ---------------------------------------------------------------- Disdetta

    @Test
    void disdettaDiUnaPrenotazioneInAttesa() {
        PrenotazioneService service = serviceAlle(TestClockConfig.ADESSO);   // 16/11 alle 09:00
        Prenotazione futura = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(futura));
        when(prenotazioneDAO.aggiornaStatoSe(7, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.ANNULLATA))
                .thenReturn(1);

        assertDoesNotThrow(() -> service.disdici(EMAIL_MARIO, 7));
    }

    @Test
    void prenotazioneConfermataNonSiPuoDisdire() {
        PrenotazioneService service = serviceAlle(TestClockConfig.ADESSO);
        Prenotazione confermata = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.CONFERMATA);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(confermata));

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> service.disdici(EMAIL_MARIO, 7));

        assertEquals("Puoi disdire solo una prenotazione ancora in attesa di check-in.", errore.getMessage());
        verify(prenotazioneDAO, never()).aggiornaStatoSe(anyInt(), any(), any());
    }

    @Test
    void nonSiPuoDisdireLaPrenotazioneDiUnAltroStudente() {
        PrenotazioneService service = serviceAlle(TestClockConfig.ADESSO);
        Prenotazione diMario = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(diMario));

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> service.disdici("s.bianchi@studenti.unisa.it", 7));

        assertEquals("La prenotazione indicata non esiste.", errore.getMessage());
        verify(prenotazioneDAO, never()).aggiornaStatoSe(anyInt(), any(), any());
    }

    @Test
    void disdettaArrivataDopoLoSchedulerVieneRifiutata() {
        // Lo Scheduler l'ha appena portata a "Scaduta": l'aggiornamento condizionale cambia 0 righe
        PrenotazioneService service = serviceAlle(LocalDateTime.of(2026, 11, 18, 9, 10));
        Prenotazione oggi = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(oggi));
        when(prenotazioneDAO.aggiornaStatoSe(7, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.ANNULLATA))
                .thenReturn(0);

        assertThrows(PrenotazioneNonValidaException.class, () -> service.disdici(EMAIL_MARIO, 7));
    }

    // ---------------------------------------------------------------- Check-in

    @Test
    void checkInNellaFinestraConfermaLaPrenotazione() {
        PrenotazioneService service = serviceAlle(LocalDateTime.of(2026, 11, 18, 9, 10));
        Prenotazione oggi = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(oggi));
        when(prenotazioneDAO.aggiornaStatoSe(7, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.CONFERMATA))
                .thenReturn(1);

        assertDoesNotThrow(() -> service.checkIn(EMAIL_MARIO, 7));
    }

    @Test
    void checkInPrimaDellInizioVieneRifiutato() {
        PrenotazioneService service = serviceAlle(LocalDateTime.of(2026, 11, 18, 8, 50));
        Prenotazione oggi = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(oggi));

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> service.checkIn(EMAIL_MARIO, 7));

        assertEquals("Il check-in sarà disponibile dalle 09:00 del 18/11/2026.", errore.getMessage());
    }

    @Test
    void checkInDopoIlTermineVieneRifiutato() {
        PrenotazioneService service = serviceAlle(LocalDateTime.of(2026, 11, 18, 9, 16));
        Prenotazione oggi = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(oggi));

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> service.checkIn(EMAIL_MARIO, 7));

        assertEquals("Il tempo per il check-in è scaduto alle 09:15.", errore.getMessage());
        verify(prenotazioneDAO, never()).aggiornaStatoSe(anyInt(), any(), any());
    }

    @Test
    void checkInAllUltimoMinutoValido() {
        // Alle 09:15 esatte il check-in è ancora possibile ("fino allo scadere")
        PrenotazioneService service = serviceAlle(LocalDateTime.of(2026, 11, 18, 9, 15));
        Prenotazione oggi = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(oggi));
        when(prenotazioneDAO.aggiornaStatoSe(7, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.CONFERMATA))
                .thenReturn(1);

        assertDoesNotThrow(() -> service.checkIn(EMAIL_MARIO, 7));
    }

    @Test
    void checkInSuPrenotazioneGiaConfermataVieneRifiutato() {
        PrenotazioneService service = serviceAlle(LocalDateTime.of(2026, 11, 18, 9, 10));
        Prenotazione confermata = prenotazione(7, MERCOLEDI_18, 9, 12, StatoPrenotazione.CONFERMATA);
        when(prenotazioneDAO.findById(7)).thenReturn(Optional.of(confermata));

        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> service.checkIn(EMAIL_MARIO, 7));

        assertEquals("Questa prenotazione non è in attesa di check-in.", errore.getMessage());
    }
}
