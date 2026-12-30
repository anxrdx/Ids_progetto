package it.unisa.studydesk.scadenze;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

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
 * Test di unità dello Scheduler: scadenza, no-show, blocco e fine del blocco (RF_GP_4).
 * "Adesso" è il 16/11/2026 alle 09:00 (TestClockConfig); regole predefinite: 3 no-show, 7 giorni.
 */
@ExtendWith(MockitoExtension.class)
class ScadenzeServiceTest {

    @Mock
    private PrenotazioneDAO prenotazioneDAO;

    @Mock
    private StudenteDAO studenteDAO;

    @Mock
    private RegoleSistemaService regoleSistemaService;

    private ScadenzeService scadenzeService;

    private Studente luca;
    private Prenotazione prenotazioneDiLuca;

    @BeforeEach
    void preparaDati() {
        scadenzeService = new ScadenzeService(prenotazioneDAO, studenteDAO, regoleSistemaService,
                TestClockConfig.CLOCK_FISSO);

        luca = new Studente("Luca", "De Rosa", "0512105555", "l.derosa@studenti.unisa.it", "hash");
        ReflectionTestUtils.setField(luca, "idUtente", 5);

        Aula falcone = new Aula("Aula Studio Falcone e Borsellino", "D2", "1",
                LocalTime.of(8, 30), LocalTime.of(19, 30), 20);
        Postazione postazione = new Postazione(falcone, 3);
        // Prenotazione dalle 08:30, check-in entro le 08:45: alle 09:00 è scaduta
        prenotazioneDiLuca = new Prenotazione(luca, postazione, LocalDate.of(2026, 11, 16),
                LocalTime.of(8, 30), LocalTime.of(11, 0), LocalDateTime.of(2026, 11, 16, 8, 45));
        ReflectionTestUtils.setField(prenotazioneDiLuca, "idPrenotazione", 21);
    }

    @Test
    void trovaLePrenotazioniConCheckInScaduto() {
        when(prenotazioneDAO.findByStatoAndScadenzaCheckInBefore(StatoPrenotazione.IN_ATTESA_DI_CHECK_IN,
                TestClockConfig.ADESSO)).thenReturn(List.of(prenotazioneDiLuca));

        assertEquals(List.of(21), scadenzeService.trovaPrenotazioniScadute());
    }

    @Test
    void primoNoShowIncrementaIlContatoreSenzaBloccare() {
        when(prenotazioneDAO.findById(21)).thenReturn(Optional.of(prenotazioneDiLuca));
        when(prenotazioneDAO.aggiornaStatoSe(21, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.SCADUTA))
                .thenReturn(1);
        when(studenteDAO.findByIdPerAggiornamento(5)).thenReturn(Optional.of(luca));
        when(regoleSistemaService.getNumeroNoShowBlocco()).thenReturn(3);

        assertTrue(scadenzeService.registraNoShow(21));

        assertEquals(1, luca.getNumeroNoShow());
        assertEquals(StatoUtente.ATTIVO, luca.getStato());
        assertNull(luca.getFineBlocco());
        verify(studenteDAO).save(luca);
    }

    @Test
    void terzoNoShowBloccaLoStudentePerSetteGiorni() {
        luca.setNumeroNoShow(2);
        when(prenotazioneDAO.findById(21)).thenReturn(Optional.of(prenotazioneDiLuca));
        when(prenotazioneDAO.aggiornaStatoSe(21, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.SCADUTA))
                .thenReturn(1);
        when(studenteDAO.findByIdPerAggiornamento(5)).thenReturn(Optional.of(luca));
        when(regoleSistemaService.getNumeroNoShowBlocco()).thenReturn(3);
        when(regoleSistemaService.getDurataBlocco()).thenReturn(7);

        assertTrue(scadenzeService.registraNoShow(21));

        assertEquals(3, luca.getNumeroNoShow());
        assertEquals(StatoUtente.BLOCCATO, luca.getStato());
        // Fine del blocco = adesso (16/11 09:00) + 7 giorni
        assertEquals(LocalDateTime.of(2026, 11, 23, 9, 0), luca.getFineBlocco());
    }

    @Test
    void sogliaPresaDalleRegoleVigenti() {
        // L'Amministratore ha portato la soglia a 1: basta un no-show per il blocco
        when(prenotazioneDAO.findById(21)).thenReturn(Optional.of(prenotazioneDiLuca));
        when(prenotazioneDAO.aggiornaStatoSe(21, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.SCADUTA))
                .thenReturn(1);
        when(studenteDAO.findByIdPerAggiornamento(5)).thenReturn(Optional.of(luca));
        when(regoleSistemaService.getNumeroNoShowBlocco()).thenReturn(1);
        when(regoleSistemaService.getDurataBlocco()).thenReturn(2);

        scadenzeService.registraNoShow(21);

        assertEquals(StatoUtente.BLOCCATO, luca.getStato());
        assertEquals(LocalDateTime.of(2026, 11, 18, 9, 0), luca.getFineBlocco());
    }

    @Test
    void checkInArrivatoPrimaDelloSchedulerNonDaNoShow() {
        // L'aggiornamento condizionale cambia 0 righe: la prenotazione non era più in attesa
        when(prenotazioneDAO.findById(21)).thenReturn(Optional.of(prenotazioneDiLuca));
        when(prenotazioneDAO.aggiornaStatoSe(21, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.SCADUTA))
                .thenReturn(0);

        assertFalse(scadenzeService.registraNoShow(21));

        assertEquals(0, luca.getNumeroNoShow());
        verify(studenteDAO, never()).findByIdPerAggiornamento(anyInt());
    }

    @Test
    void studenteGiaBloccatoNonVieneBloccatoDiNuovo() {
        // Il blocco non si allunga con un no-show arrivato durante il blocco
        luca.setStato(StatoUtente.BLOCCATO);
        luca.setNumeroNoShow(3);
        luca.setFineBlocco(LocalDateTime.of(2026, 11, 20, 23, 59));
        when(prenotazioneDAO.findById(21)).thenReturn(Optional.of(prenotazioneDiLuca));
        when(prenotazioneDAO.aggiornaStatoSe(21, StatoPrenotazione.IN_ATTESA_DI_CHECK_IN, StatoPrenotazione.SCADUTA))
                .thenReturn(1);
        when(studenteDAO.findByIdPerAggiornamento(5)).thenReturn(Optional.of(luca));
        when(regoleSistemaService.getNumeroNoShowBlocco()).thenReturn(3);

        scadenzeService.registraNoShow(21);

        assertEquals(4, luca.getNumeroNoShow());
        assertEquals(LocalDateTime.of(2026, 11, 20, 23, 59), luca.getFineBlocco());
    }

    @Test
    void bloccoFinitoRiportaLoStudenteAttivoEAzzeraIContatori() {
        luca.setStato(StatoUtente.BLOCCATO);
        luca.setNumeroNoShow(3);
        luca.setFineBlocco(LocalDateTime.of(2026, 11, 15, 23, 59));   // ieri
        when(studenteDAO.findByIdPerAggiornamento(5)).thenReturn(Optional.of(luca));

        assertTrue(scadenzeService.sbloccaStudente(5));

        assertEquals(StatoUtente.ATTIVO, luca.getStato());
        assertEquals(0, luca.getNumeroNoShow());
        assertNull(luca.getFineBlocco());
    }

    @Test
    void bloccoNonAncoraFinitoNonSbloccaLoStudente() {
        luca.setStato(StatoUtente.BLOCCATO);
        luca.setFineBlocco(LocalDateTime.of(2026, 11, 20, 23, 59));   // tra quattro giorni
        when(studenteDAO.findByIdPerAggiornamento(5)).thenReturn(Optional.of(luca));

        assertFalse(scadenzeService.sbloccaStudente(5));

        assertEquals(StatoUtente.BLOCCATO, luca.getStato());
    }

    @Test
    void trovaGliStudentiConBloccoFinito() {
        when(studenteDAO.findByStatoAndFineBloccoBefore(StatoUtente.BLOCCATO, TestClockConfig.ADESSO))
                .thenReturn(List.of(luca));

        assertEquals(List.of(5), scadenzeService.trovaStudentiDaSbloccare());
    }
}
