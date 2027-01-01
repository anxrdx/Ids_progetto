package it.unisa.studydesk.aule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.studydesk.config.TestClockConfig;
import it.unisa.studydesk.dao.AulaDAO;
import it.unisa.studydesk.dao.ChiusuraDAO;
import it.unisa.studydesk.dao.PostazioneDAO;
import it.unisa.studydesk.dao.PrenotazioneDAO;
import it.unisa.studydesk.model.Aula;
import it.unisa.studydesk.model.Postazione;

/**
 * Test di unità della gestione delle aule di AulaService (RF_GA_1): aggiunta con la creazione
 * delle postazioni, verifica dei dati, modifica del numero di postazioni ed eliminazione.
 * I DAO sono mock; l'orologio è fisso al 16/11/2026 alle 09:00 (TestClockConfig).
 *
 * <p>Autore: Andrea Zottoli.</p>
 */
@ExtendWith(MockitoExtension.class)
class AulaServiceTest {

    private static final LocalDate OGGI = LocalDate.of(2026, 11, 16);
    private static final int ID_AULA = 1;

    @Mock
    private AulaDAO aulaDAO;

    @Mock
    private PostazioneDAO postazioneDAO;

    @Mock
    private ChiusuraDAO chiusuraDAO;

    @Mock
    private PrenotazioneDAO prenotazioneDAO;

    @Captor
    private ArgumentCaptor<List<Postazione>> postazioniCaptor;

    private AulaService aulaService;

    /** Aula di prova con 20 postazioni, come l'Aula Studio Falcone e Borsellino dei dati iniziali. */
    private Aula aula;

    @BeforeEach
    void preparaDati() {
        aulaService = new AulaService(aulaDAO, postazioneDAO, chiusuraDAO, prenotazioneDAO,
                TestClockConfig.CLOCK_FISSO);
        aula = new Aula("Aula Studio Falcone e Borsellino", "D2", "1",
                LocalTime.of(8, 30), LocalTime.of(19, 30), 20);
    }

    /** Le postazioni da 1 a "quante" dell'aula di prova. */
    private List<Postazione> postazioni(int quante) {
        List<Postazione> lista = new ArrayList<>();
        for (int numero = 1; numero <= quante; numero++) {
            lista.add(new Postazione(aula, numero));
        }
        return lista;
    }

    @Test
    void aggiuntaValidaCreaLAulaELePostazioni() {
        when(aulaDAO.existsByNome("Aula Studio Fisica")).thenReturn(false);
        when(aulaDAO.save(any(Aula.class))).thenAnswer(invocazione -> invocazione.getArgument(0));

        Aula nuova = aulaService.aggiungiAula(" Aula Studio Fisica ", "F3", "Terra", "09:00", "18:00", "3");

        assertEquals("Aula Studio Fisica", nuova.getNome());
        assertEquals(LocalTime.of(9, 0), nuova.getOrarioApertura());
        assertEquals(3, nuova.getNumeroPostazioni());

        verify(postazioneDAO).saveAll(postazioniCaptor.capture());
        List<Postazione> create = postazioniCaptor.getValue();
        assertEquals(3, create.size());
        assertEquals(1, create.get(0).getNumero());
        assertEquals(3, create.get(2).getNumero());
    }

    @ParameterizedTest(name = "{6}")
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
            "\"\"           | F3 | Terra | 09:00 | 18:00 | 20    | nome             | Il campo “Nome” non è compilato.",
            "Aula Fisica    | F3 | \"\"  | 09:00 | 18:00 | 20    | piano            | Il campo “Piano” non è compilato.",
            "Aula Fisica    | F3 | Terra | \"\"  | 18:00 | 20    | orarioApertura   | Il campo “Orario di apertura” non è compilato.",
            "Aula Fisica    | F3 | Terra | nove  | 18:00 | 20    | orarioApertura   | Il valore del campo “Orario di apertura” non è un orario valido (hh:mm).",
            "Aula Fisica    | F3 | Terra | 18:00 | 09:00 | 20    | orarioChiusura   | L'orario di chiusura deve essere successivo all'orario di apertura.",
            "Aula Fisica    | F3 | Terra | 09:00 | 18:00 | \"\"  | numeroPostazioni | Il campo “Numero di postazioni” non è compilato.",
            "Aula Fisica    | F3 | Terra | 09:00 | 18:00 | venti | numeroPostazioni | Il valore del campo “Numero di postazioni” non è un numero intero.",
            "Aula Fisica    | F3 | Terra | 09:00 | 18:00 | 0     | numeroPostazioni | Il valore del campo “Numero di postazioni” è fuori dai limiti: deve essere compreso tra 1 e 200.",
            "Aula Fisica    | F3 | Terra | 09:00 | 18:00 | 201   | numeroPostazioni | Il valore del campo “Numero di postazioni” è fuori dai limiti: deve essere compreso tra 1 e 200."
    })
    void datiNonValidiVengonoRifiutati(String nome, String edificio, String piano, String apertura,
                                       String chiusura, String postazioni, String campo, String messaggio) {
        AulaNonValidaException errore = assertThrows(AulaNonValidaException.class,
                () -> aulaService.aggiungiAula(nome, edificio, piano, apertura, chiusura, postazioni));

        assertEquals(campo, errore.getCampo());
        assertEquals(messaggio, errore.getMessage());
        verify(aulaDAO, never()).save(any());
    }

    @Test
    void nomeGiaUsatoVieneRifiutato() {
        when(aulaDAO.existsByNome("Aula Studio Informatica")).thenReturn(true);

        AulaNonValidaException errore = assertThrows(AulaNonValidaException.class,
                () -> aulaService.aggiungiAula("Aula Studio Informatica", "F2", "2", "08:30", "20:00", "30"));

        assertEquals("nome", errore.getCampo());
        assertEquals("Esiste già un'aula con questo nome.", errore.getMessage());
        verify(aulaDAO, never()).save(any());
    }

    @Test
    void aumentoDellePostazioniAggiungeQuelleMancanti() {
        when(aulaDAO.findById(ID_AULA)).thenReturn(Optional.of(aula));
        when(aulaDAO.existsByNomeAndIdAulaNot("Aula Studio Falcone e Borsellino", ID_AULA)).thenReturn(false);

        aulaService.modificaAula(ID_AULA, "Aula Studio Falcone e Borsellino", "D2", "1", "08:30", "19:30", "22");

        verify(postazioneDAO).saveAll(postazioniCaptor.capture());
        List<Postazione> aggiunte = postazioniCaptor.getValue();
        assertEquals(2, aggiunte.size());
        assertEquals(21, aggiunte.get(0).getNumero());
        assertEquals(22, aggiunte.get(1).getNumero());
        assertEquals(22, aula.getNumeroPostazioni());
        verify(aulaDAO).save(aula);
    }

    @Test
    void riduzioneSenzaPrenotazioniEliminaLeUltimePostazioni() {
        when(aulaDAO.findById(ID_AULA)).thenReturn(Optional.of(aula));
        when(aulaDAO.existsByNomeAndIdAulaNot("Aula Studio Falcone e Borsellino", ID_AULA)).thenReturn(false);
        when(prenotazioneDAO.existsByPostazioneAulaIdAulaAndPostazioneNumeroGreaterThan(ID_AULA, 15))
                .thenReturn(false);
        when(postazioneDAO.findByAulaIdAulaOrderByNumeroAsc(ID_AULA)).thenReturn(postazioni(20));

        aulaService.modificaAula(ID_AULA, "Aula Studio Falcone e Borsellino", "D2", "1", "08:30", "19:30", "15");

        verify(postazioneDAO).deleteAll(postazioniCaptor.capture());
        List<Postazione> eliminate = postazioniCaptor.getValue();
        assertEquals(5, eliminate.size());
        assertEquals(16, eliminate.get(0).getNumero());
        assertEquals(20, eliminate.get(4).getNumero());
        assertEquals(15, aula.getNumeroPostazioni());
    }

    @Test
    void riduzioneConPrenotazioniVieneRifiutata() {
        when(aulaDAO.findById(ID_AULA)).thenReturn(Optional.of(aula));
        when(aulaDAO.existsByNomeAndIdAulaNot("Aula Studio Falcone e Borsellino", ID_AULA)).thenReturn(false);
        when(prenotazioneDAO.existsByPostazioneAulaIdAulaAndPostazioneNumeroGreaterThan(ID_AULA, 15))
                .thenReturn(true);

        AulaNonValidaException errore = assertThrows(AulaNonValidaException.class,
                () -> aulaService.modificaAula(ID_AULA, "Aula Studio Falcone e Borsellino", "D2", "1",
                        "08:30", "19:30", "15"));

        assertEquals("numeroPostazioni", errore.getCampo());
        assertEquals("Non è possibile ridurre le postazioni a 15: le postazioni da 16 a 20 hanno prenotazioni.",
                errore.getMessage());
        verify(postazioneDAO, never()).deleteAll(anyList());
        assertEquals(20, aula.getNumeroPostazioni());
    }

    @Test
    void nomeDiUnAltraAulaVieneRifiutatoNellaModifica() {
        when(aulaDAO.findById(ID_AULA)).thenReturn(Optional.of(aula));
        when(aulaDAO.existsByNomeAndIdAulaNot("Aula Studio Informatica", ID_AULA)).thenReturn(true);

        AulaNonValidaException errore = assertThrows(AulaNonValidaException.class,
                () -> aulaService.modificaAula(ID_AULA, "Aula Studio Informatica", "D2", "1",
                        "08:30", "19:30", "20"));

        assertEquals("nome", errore.getCampo());
        verify(aulaDAO, never()).save(any());
    }

    @Test
    void aulaConPrenotazioniNonSiElimina() {
        when(aulaDAO.findById(ID_AULA)).thenReturn(Optional.of(aula));
        when(prenotazioneDAO.existsByPostazioneAulaIdAula(ID_AULA)).thenReturn(true);

        AulaNonValidaException errore = assertThrows(AulaNonValidaException.class,
                () -> aulaService.eliminaAula(ID_AULA));

        assertEquals("Non è possibile eliminare l'aula “Aula Studio Falcone e Borsellino”: ha delle prenotazioni, "
                + "che devono restare nello storico degli studenti.", errore.getMessage());
        verify(aulaDAO, never()).delete(any());
    }

    @Test
    void aulaSenzaPrenotazioniVieneEliminata() {
        when(aulaDAO.findById(ID_AULA)).thenReturn(Optional.of(aula));
        when(prenotazioneDAO.existsByPostazioneAulaIdAula(ID_AULA)).thenReturn(false);

        aulaService.eliminaAula(ID_AULA);

        verify(aulaDAO).delete(aula);
    }

    @Test
    void aulaInesistenteNonSiElimina() {
        when(aulaDAO.findById(99)).thenReturn(Optional.empty());

        AulaNonValidaException errore = assertThrows(AulaNonValidaException.class,
                () -> aulaService.eliminaAula(99));

        assertEquals("L'aula selezionata non esiste.", errore.getMessage());
    }

    @Test
    void elencoMostraLoStatoDiOggi() {
        Aula umanistica = new Aula("Aula Studio Umanistica", "C1", "Terra",
                LocalTime.of(9, 0), LocalTime.of(17, 0), 35);
        when(aulaDAO.findAllByOrderByNomeAsc()).thenReturn(List.of(aula, umanistica));
        // La prima aula è aperta oggi, la seconda ha una chiusura proprio oggi (16/11/2026)
        when(chiusuraDAO.existsByAulaIdAulaAndData(any(), eq(OGGI))).thenReturn(false, true);

        List<AulaGestione> elenco = aulaService.getElencoAule();

        assertEquals(2, elenco.size());
        assertFalse(elenco.get(0).chiusaOggi());
        assertTrue(elenco.get(1).chiusaOggi());
    }
}