package it.unisa.studydesk.utenti;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;

import it.unisa.studydesk.dao.StudenteDAO;
import it.unisa.studydesk.dao.UtenteDAO;
import it.unisa.studydesk.model.Ruolo;
import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;
import it.unisa.studydesk.model.UtenteRegistrato;
import it.unisa.studydesk.regole.RegoleSistemaService;

/** Test di unità di UtenteService (RF_GS_3): DAO, PasswordEncoder e RegoleSistemaService sono mock. */
@ExtendWith(MockitoExtension.class)
class UtenteServiceTest {

    private static final String HASH = "HASH";

    @Mock
    private UtenteDAO utenteDAO;

    @Mock
    private StudenteDAO studenteDAO;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RegoleSistemaService regoleSistemaService;

    @InjectMocks
    private UtenteService utenteService;

    private Studente luca() {
        Studente luca = new Studente("Luca", "De Rosa", "0512103890", "l.derosa@studenti.unisa.it", HASH);
        luca.setStato(StatoUtente.BLOCCATO);
        luca.setNumeroNoShow(3);
        luca.setFineBlocco(LocalDateTime.of(2026, 11, 20, 9, 0));
        return luca;
    }

    private UtenteRegistrato giuseppe() {
        return new UtenteRegistrato("Giuseppe", "Esposito", "g.esposito@unisa.it", HASH, Ruolo.GESTORE);
    }

    @Test
    void ricercaPerMatricolaOCognome() {
        Studente luca = luca();
        UtenteRegistrato giuseppe = giuseppe();
        when(utenteDAO.findAll(any(Sort.class))).thenReturn(List.of(luca, giuseppe));

        assertEquals(List.of(luca, giuseppe), utenteService.elencoUtenti(""));
        assertEquals(List.of(luca), utenteService.elencoUtenti("0512103890"));
        assertEquals(List.of(giuseppe), utenteService.elencoUtenti("espo"));
        assertEquals(List.of(), utenteService.elencoUtenti("bianchi"));
    }

    @Test
    void sbloccoRiportaLoStudenteAttivoEAzzeraINoShow() {
        Studente luca = luca();
        when(studenteDAO.findByIdPerAggiornamento(5)).thenReturn(Optional.of(luca));

        utenteService.sbloccaStudente(5);

        assertEquals(StatoUtente.ATTIVO, luca.getStato());
        assertEquals(0, luca.getNumeroNoShow());
        assertNull(luca.getFineBlocco());
        verify(studenteDAO).save(luca);
    }

    @Test
    void sbloccoDiUnoStudenteNonBloccatoVieneRifiutato() {
        Studente mario = new Studente("Mario", "Rossi", "0512105432", "m.rossi@studenti.unisa.it", HASH);
        when(studenteDAO.findByIdPerAggiornamento(3)).thenReturn(Optional.of(mario));

        assertThrows(OperazioneUtenteNonValidaException.class, () -> utenteService.sbloccaStudente(3));
        verify(studenteDAO, never()).save(any());
    }

    @Test
    void disattivazioneDiUnAccount() {
        UtenteRegistrato giuseppe = giuseppe();
        when(utenteDAO.findById(2)).thenReturn(Optional.of(giuseppe));

        utenteService.disattivaAccount(2, "a.russo@unisa.it");

        assertEquals(StatoUtente.DISATTIVATO, giuseppe.getStato());
        verify(utenteDAO).save(giuseppe);
    }

    @Test
    void lAmministratoreNonPuoDisattivareIlProprioAccount() {
        UtenteRegistrato antonio = new UtenteRegistrato("Antonio", "Russo", "a.russo@unisa.it", HASH,
                Ruolo.AMMINISTRATORE);
        when(utenteDAO.findById(1)).thenReturn(Optional.of(antonio));

        assertThrows(OperazioneUtenteNonValidaException.class,
                () -> utenteService.disattivaAccount(1, "a.russo@unisa.it"));
        verify(utenteDAO, never()).save(any());
    }

    @Test
    void creazioneDiUnGestore() {
        when(utenteDAO.existsByEmail("f.neri@unisa.it")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn(HASH);
        when(utenteDAO.save(any(UtenteRegistrato.class))).thenAnswer(invocazione -> invocazione.getArgument(0));

        UtenteRegistrato gestore = utenteService.creaGestore("Francesca", "Neri", "F.Neri@unisa.it", "Password123!");

        assertEquals(Ruolo.GESTORE, gestore.getRuolo());
        assertEquals("f.neri@unisa.it", gestore.getEmail());
        assertNull(gestore.getMatricola());
        assertEquals(StatoUtente.ATTIVO, gestore.getStato());
    }

    @Test
    void gestoreConEmailGiaUsataVieneRifiutato() {
        when(utenteDAO.existsByEmail("g.esposito@unisa.it")).thenReturn(true);

        OperazioneUtenteNonValidaException errore = assertThrows(OperazioneUtenteNonValidaException.class,
                () -> utenteService.creaGestore("Giuseppe", "Esposito", "g.esposito@unisa.it", "Password123!"));

        assertEquals("email", errore.getCampo());
        verify(utenteDAO, never()).save(any());
    }

    @Test
    void gestoreConPasswordCortaVieneRifiutato() {
        OperazioneUtenteNonValidaException errore = assertThrows(OperazioneUtenteNonValidaException.class,
                () -> utenteService.creaGestore("Francesca", "Neri", "f.neri@unisa.it", "corta"));

        assertEquals("password", errore.getCampo());
        verify(utenteDAO, never()).save(any());
    }
}