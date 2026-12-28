package it.unisa.studydesk.regole;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.studydesk.dao.RegoleSistemaDAO;
import it.unisa.studydesk.model.RegoleSistema;

/**
 * Test di unità di RegoleSistemaService: il DAO è sostituito da un mock (Test Plan, testing di unità).
 * I casi della modifica riprendono gli input dei test case TC_GS_1 – TC_GS_14 del TCS;
 * le regole attuali sono quelle iniziali di RNF_OP_1 (4 ore, 15 minuti, 3 no-show, 7 giorni).
 */
@ExtendWith(MockitoExtension.class)
class RegoleSistemaServiceTest {

    @Mock
    private RegoleSistemaDAO regoleSistemaDAO;

    @InjectMocks
    private RegoleSistemaService regoleSistemaService;

    /** Regole attuali (4, 15, 3, 7) restituite dal DAO. */
    private RegoleSistema regoleAttuali() {
        RegoleSistema regole = mock(RegoleSistema.class);
        lenient().when(regole.getDurataMassima()).thenReturn(4);
        lenient().when(regole.getTempoCheckIn()).thenReturn(15);
        lenient().when(regole.getNumeroNoShowBlocco()).thenReturn(3);
        lenient().when(regole.getDurataBlocco()).thenReturn(7);
        when(regoleSistemaDAO.findById(RegoleSistema.ID_UNICO)).thenReturn(Optional.of(regole));
        return regole;
    }

    @Test
    void restituisceIValoriAttualiDelleRegole() {
        regoleAttuali();

        assertEquals(4, regoleSistemaService.getDurataMassima());
        assertEquals(15, regoleSistemaService.getTempoCheckIn());
        assertEquals(3, regoleSistemaService.getNumeroNoShowBlocco());
        assertEquals(7, regoleSistemaService.getDurataBlocco());
    }

    @Test
    void segnalaRegoleNonInizializzate() {
        when(regoleSistemaDAO.findById(RegoleSistema.ID_UNICO)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> regoleSistemaService.getDurataMassima());
    }

    /** TC_GS_1 – TC_GS_12: un valore non compilato, non intero o fuori dai limiti (flussi 4.a, 4.b, 4.c). */
    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "TC_GS_1,  '',   15,   3,   7,   durataMassima,      non è compilato",
            "TC_GS_2,  '3,5', 15,  3,   7,   durataMassima,      non è un numero intero",
            "TC_GS_3,  13,   15,   3,   7,   durataMassima,      compreso tra 1 e 12",
            "TC_GS_4,  6,    '',   3,   7,   tempoCheckIn,       non è compilato",
            "TC_GS_5,  6,    10.5, 3,   7,   tempoCheckIn,       non è un numero intero",
            "TC_GS_6,  6,    90,   3,   7,   tempoCheckIn,       compreso tra 5 e 60",
            "TC_GS_7,  6,    20,   '',  7,   numeroNoShowBlocco, non è compilato",
            "TC_GS_8,  6,    20,   due, 7,   numeroNoShowBlocco, non è un numero intero",
            "TC_GS_9,  6,    20,   0,   7,   numeroNoShowBlocco, compreso tra 1 e 10",
            "TC_GS_10, 6,    20,   5,   '',  durataBlocco,       non è compilato",
            "TC_GS_11, 6,    20,   5,   '7,5', durataBlocco,     non è un numero intero",
            "TC_GS_12, 6,    20,   5,   45,  durataBlocco,       compreso tra 1 e 30"
    })
    void valoreNonValidoVieneSegnalato(String testCase, String durataMassima, String tempoCheckIn,
                                       String numeroNoShow, String durataBlocco,
                                       String campoAtteso, String messaggioAtteso) {

        RegoleNonValideException errore = assertThrows(RegoleNonValideException.class,
                () -> regoleSistemaService.modificaRegole(durataMassima, tempoCheckIn, numeroNoShow, durataBlocco));

        assertEquals(campoAtteso, errore.getCampo());
        assertTrue(errore.getMessage().contains(messaggioAtteso), errore.getMessage());
        verify(regoleSistemaDAO, never()).save(any());
    }

    /** TC_GS_13: nessun valore modificato (flusso 4.d). */
    @Test
    void nessunaModificaVieneSegnalata() {
        regoleAttuali();

        RegoleNonValideException errore = assertThrows(RegoleNonValideException.class,
                () -> regoleSistemaService.modificaRegole("4", "15", "3", "7"));

        assertNull(errore.getCampo());
        assertEquals("Non ci sono modifiche da salvare.", errore.getMessage());
        verify(regoleSistemaDAO, never()).save(any());
    }

    /** TC_GS_14: valori validi e modificati, che vengono salvati (passo 5). */
    @Test
    void modificheValideVengonoSalvate() {
        RegoleSistema regole = regoleAttuali();

        regoleSistemaService.modificaRegole("6", "20", "5", "10");

        verify(regole).setDurataMassima(6);
        verify(regole).setTempoCheckIn(20);
        verify(regole).setNumeroNoShowBlocco(5);
        verify(regole).setDurataBlocco(10);
        verify(regoleSistemaDAO).save(regole);
    }

    /** Gli spazi prima e dopo il numero non rendono il valore non valido. */
    @Test
    void spaziAttornoAlValoreVengonoIgnorati() {
        RegoleSistema regole = regoleAttuali();

        regoleSistemaService.modificaRegole(" 6 ", "20", "5", "10");

        verify(regole).setDurataMassima(6);
        verify(regoleSistemaDAO).save(regole);
    }
}