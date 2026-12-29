package it.unisa.studydesk.prenotazioni;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import it.unisa.studydesk.aule.AulaService;
import it.unisa.studydesk.config.TestClockConfig;
import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.dao.StudenteDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.StatoPrenotazione;
import it.unisa.studydesk.regole.RegoleSistemaService;

/**
 * Test di unità della ricerca delle aule (PrenotazioneService.cercaAuleDisponibili).
 * DAO, AulaService e RegoleSistemaService sono sostituiti da mock (Test Plan, testing di unità).
 * "Adesso" è il 16/11/2026 alle 09:00 (TestClockConfig); la ricerca è per il 18/11/2026, come nel mock-up MU_3.
 */
@ExtendWith(MockitoExtension.class)
class PrenotazioneServiceTest {

    private static final LocalDate DATA = LocalDate.of(2026, 11, 18);
    private static final LocalTime ORE_9 = LocalTime.of(9, 0);
    private static final LocalTime ORE_13 = LocalTime.of(13, 0);

    @Mock
    private PrenotazioneDAO prenotazioneDAO;

    @Mock
    private StudenteDAO studenteDAO;

    @Mock
    private AulaService aulaService;

    @Mock
    private RegoleSistemaService regoleSistemaService;

    private PrenotazioneService prenotazioneService;

    @BeforeEach
    void creaService() {
        // Le due verifiche sono quelle vere; ricevono l'orologio fisso e le regole finte
        VerificaDatiRichiesta verificaDati = new VerificaDatiRichiesta(TestClockConfig.CLOCK_FISSO);
        VerificaDurataMassima verificaDurata = new VerificaDurataMassima(regoleSistemaService);

        // La ricerca usa solo queste due verifiche; la lista completa la prova PrenotaPostazioneTest
        prenotazioneService = new PrenotazioneService(prenotazioneDAO, studenteDAO, aulaService,
                regoleSistemaService, List.of(verificaDati, verificaDurata), verificaDati, verificaDurata);
    }

    /** Crea un'aula con id (l'id di solito lo assegna il database, qui lo impostiamo a mano). */
    private static Aula aula(int id, String nome, String apertura, String chiusura, int posti) {
        Aula aula = new Aula(nome, "D2", "1", LocalTime.parse(apertura), LocalTime.parse(chiusura), posti);
        ReflectionTestUtils.setField(aula, "idAula", id);
        return aula;
    }

    @Test
    void aulaApertaMostraIPostiLiberiSulTotale() {
        Aula falcone = aula(1, "Aula Studio Falcone e Borsellino", "08:30", "19:30", 20);
        when(regoleSistemaService.getDurataMassima()).thenReturn(4);
        when(aulaService.getAule()).thenReturn(List.of(falcone));
        when(aulaService.isChiusa(1, DATA)).thenReturn(false);
        when(prenotazioneDAO.contaPostazioniOccupate(1, DATA, ORE_9, ORE_13, StatoPrenotazione.ATTIVE))
                .thenReturn(7L);

        List<AulaDisponibile> aule = prenotazioneService.cercaAuleDisponibili(DATA, ORE_9, ORE_13);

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
        when(aulaService.isChiusa(4, DATA)).thenReturn(true);

        List<AulaDisponibile> aule = prenotazioneService.cercaAuleDisponibili(DATA, ORE_9, ORE_13);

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

        List<AulaDisponibile> aule = prenotazioneService.cercaAuleDisponibili(DATA, ORE_9, ORE_13);

        assertTrue(aule.isEmpty());
    }

    @Test
    void oraDiFineNonSuccessivaVieneRifiutata() {
        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.cercaAuleDisponibili(DATA, ORE_13, ORE_9));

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
                () -> prenotazioneService.cercaAuleDisponibili(DATA, ORE_9, ore14));

        assertEquals("La fascia oraria non può superare 4 ore.", errore.getMessage());
    }

    @Test
    void campiNonCompilatiVengonoRifiutati() {
        PrenotazioneNonValidaException errore = assertThrows(PrenotazioneNonValidaException.class,
                () -> prenotazioneService.cercaAuleDisponibili(DATA, null, ORE_13));

        assertEquals("Indica data, ora di inizio e ora di fine.", errore.getMessage());
    }
}
