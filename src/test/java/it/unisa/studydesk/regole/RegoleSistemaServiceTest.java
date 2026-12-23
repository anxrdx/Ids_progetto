package it.unisa.studydesk.regole;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.studydesk.dao.RegoleSistemaDAO;
import it.unisa.studydesk.model.RegoleSistema;

/** Test di unità della lettura delle regole di sistema: il DAO è sostituito da un mock. */
@ExtendWith(MockitoExtension.class)
class RegoleSistemaServiceTest {

    @Mock
    private RegoleSistemaDAO regoleSistemaDAO;

    @InjectMocks
    private RegoleSistemaService regoleSistemaService;

    @Test
    void restituisceIValoriAttualiDelleRegole() {
        // Valori iniziali di RNF_OP_1: 4 ore, 15 minuti, 3 no-show, 7 giorni
        RegoleSistema regole = mock(RegoleSistema.class);
        when(regole.getDurataMassima()).thenReturn(4);
        when(regole.getTempoCheckIn()).thenReturn(15);
        when(regole.getNumeroNoShowBlocco()).thenReturn(3);
        when(regole.getDurataBlocco()).thenReturn(7);
        when(regoleSistemaDAO.findById(RegoleSistema.ID_UNICO)).thenReturn(Optional.of(regole));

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
}