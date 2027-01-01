
package it.unisa.studydesk.aule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.studydesk.config.TestClockConfig;
import it.unisa.studydesk.dao.AulaDAO;
import it.unisa.studydesk.dao.ChiusuraDAO;
import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.Prenotazione;
import it.unisa.studydesk.model.StatoPrenotazione;

@ExtendWith(MockitoExtension.class)
class ChiusuraServiceTest {

    private static final LocalDate DATA_PASSATA =
            LocalDate.of(2026, 11, 12);

    private static final LocalDate DATA_FUTURA =
            LocalDate.of(2026, 11, 18);

    @Mock
    private AulaDAO aulaDAO;

    @Mock
    private ChiusuraDAO chiusuraDAO;

    @Mock
    private PrenotazioneDAO prenotazioneDAO;

    private ChiusuraService chiusuraService;

    private Aula aula;

    @BeforeEach
    void preparaDati() {
        chiusuraService = new ChiusuraService(
                aulaDAO,
                chiusuraDAO,
                prenotazioneDAO,
                TestClockConfig.CLOCK_FISSO);

        aula = new Aula(
                "Aula Studio Falcone e Borsellino",
                "D2",
                "1",
                java.time.LocalTime.of(8, 30),
                java.time.LocalTime.of(19, 30),
                20);
    }

    // TC_GA_1: motivo non compilato

    @Test
    void motivoVuotoVieneRifiutato() {
        IllegalArgumentException errore = assertThrows(
                IllegalArgumentException.class,
                () -> chiusuraService.chiudiAula(
                        1, DATA_FUTURA, "   "));

        assertEquals(
                "Il campo “Motivo” non è compilato.",
                errore.getMessage());

        verify(aulaDAO, never()).findById(1);
        verify(chiusuraDAO, never()).save(
                org.mockito.ArgumentMatchers.any());
    }

    // TC_GA_2: data passata

    @Test
    void dataPassataVieneRifiutata() {
        IllegalArgumentException errore = assertThrows(
                IllegalArgumentException.class,
                () -> chiusuraService.chiudiAula(
                        1, DATA_PASSATA, "Manutenzione"));

        assertEquals(
                "Non è possibile chiudere un'aula in una data già passata.",
                errore.getMessage());

        verify(aulaDAO, never()).findById(1);
        verify(chiusuraDAO, never()).save(
                org.mockito.ArgumentMatchers.any());
    }

    // TC_GA_3: chiusura già esistente

    @Test
    void chiusuraGiaEsistenteVieneRifiutata() {
        when(aulaDAO.findById(1)).thenReturn(Optional.of(aula));
        when(chiusuraDAO.existsByAulaIdAulaAndData(1, DATA_FUTURA))
                .thenReturn(true);

        IllegalArgumentException errore = assertThrows(
                IllegalArgumentException.class,
                () -> chiusuraService.chiudiAula(
                        1, DATA_FUTURA, "Manutenzione"));

        assertEquals(
                "Esiste già una chiusura per l'Aula Studio Falcone e Borsellino "
                        + "in data 18/11/2026.",
                errore.getMessage());

        verify(chiusuraDAO, never()).save(
                org.mockito.ArgumentMatchers.any());
    }

    // TC_GA_4: chiusura senza prenotazioni

    @Test
    void chiusuraSenzaPrenotazioniVieneRegistrata() {
        when(aulaDAO.findById(1)).thenReturn(Optional.of(aula));
        when(chiusuraDAO.existsByAulaIdAulaAndData(1, DATA_FUTURA))
                .thenReturn(false);
        when(prenotazioneDAO
                .findByPostazioneAulaIdAulaAndDataAndStatoIn(
                        1, DATA_FUTURA, StatoPrenotazione.ATTIVE))
                .thenReturn(List.of());

        int annullate = chiusuraService.chiudiAula(
                1, DATA_FUTURA, "Manutenzione");

        assertEquals(0, annullate);

        verify(chiusuraDAO).save(
                org.mockito.ArgumentMatchers.any());

        verify(prenotazioneDAO).saveAll(List.of());
    }

    // TC_GA_5: chiusura con prenotazioni attive

    @Test
    void chiusuraAnnullaLePrenotazioniAttive() {
        Prenotazione prenotazione1 = org.mockito.Mockito.mock(
                Prenotazione.class);
        Prenotazione prenotazione2 = org.mockito.Mockito.mock(
                Prenotazione.class);

        when(aulaDAO.findById(1)).thenReturn(Optional.of(aula));
        when(chiusuraDAO.existsByAulaIdAulaAndData(1, DATA_FUTURA))
                .thenReturn(false);
        when(prenotazioneDAO
                .findByPostazioneAulaIdAulaAndDataAndStatoIn(
                        1, DATA_FUTURA, StatoPrenotazione.ATTIVE))
                .thenReturn(List.of(prenotazione1, prenotazione2));

        int annullate = chiusuraService.chiudiAula(
                1, DATA_FUTURA, "Manutenzione");

        assertEquals(2, annullate);

        verify(chiusuraDAO).save(
                org.mockito.ArgumentMatchers.any());

        verify(prenotazione1).setStato(StatoPrenotazione.ANNULLATA);
        verify(prenotazione2).setStato(StatoPrenotazione.ANNULLATA);

        verify(prenotazioneDAO).saveAll(
                List.of(prenotazione1, prenotazione2));
    }
}
