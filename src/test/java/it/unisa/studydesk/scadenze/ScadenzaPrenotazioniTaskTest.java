package it.unisa.studydesk.scadenze;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Test di unità del task schedulato: un errore su una prenotazione non ferma le altre (SDD).
 */
@ExtendWith(MockitoExtension.class)
class ScadenzaPrenotazioniTaskTest {

    @Mock
    private ScadenzeService scadenzeService;

    @InjectMocks
    private ScadenzaPrenotazioniTask task;

    @Test
    void unErroreSuUnaPrenotazioneNonFermaLeAltre() {
        when(scadenzeService.trovaPrenotazioniScadute()).thenReturn(List.of(21, 22, 23));
        // lenient: registraNoShow viene chiamato anche con 21 e 23, che non hanno uno stubbing proprio
        lenient().when(scadenzeService.registraNoShow(22)).thenThrow(new IllegalStateException("database non raggiungibile"));
        when(scadenzeService.trovaStudentiDaSbloccare()).thenReturn(List.of(5));

        task.eseguiCiclo();

        // La 21 e la 23 sono elaborate anche se la 22 ha dato errore; poi si passa agli sblocchi
        verify(scadenzeService).registraNoShow(21);
        verify(scadenzeService).registraNoShow(23);
        verify(scadenzeService).sbloccaStudente(5);
    }
}
