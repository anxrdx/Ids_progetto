package it.unisa.studydesk.registrazione;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import it.unisa.studydesk.dao.StudenteDAO;
import it.unisa.studydesk.dao.UtenteDAO;
import it.unisa.studydesk.model.Ruolo;
import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;

/** Test di unità di RegistrazioneService (RF_GS_1): DAO e PasswordEncoder sono sostituiti da mock. */
@ExtendWith(MockitoExtension.class)
class RegistrazioneServiceTest {

    @Mock
    private UtenteDAO utenteDAO;

    @Mock
    private StudenteDAO studenteDAO;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private RegistrazioneService registrazioneService;

    @Test
    void registraUnoStudenteValido() {
        when(utenteDAO.existsByEmail("n.verdi@studenti.unisa.it")).thenReturn(false);
        when(utenteDAO.existsByMatricola("0512109999")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("HASH");
        when(studenteDAO.save(any(Studente.class))).thenAnswer(invocazione -> invocazione.getArgument(0));

        Studente studente = registrazioneService.registraStudente(" Nicola ", "Verdi", "0512109999",
                "N.Verdi@studenti.unisa.it", "Password123!", "Password123!");

        assertEquals("Nicola", studente.getNome());
        assertEquals("n.verdi@studenti.unisa.it", studente.getEmail());
        assertEquals("HASH", studente.getPasswordHash());
        assertEquals(Ruolo.STUDENTE, studente.getRuolo());
        assertEquals(StatoUtente.ATTIVO, studente.getStato());
        assertEquals(0, studente.getNumeroNoShow());
    }

    @ParameterizedTest(name = "{6}")
    @CsvSource({
            "'',    Verdi, 0512109999, n.verdi@studenti.unisa.it, Password123!, Password123!, nome",
            "Nicola, Verdi, '',        n.verdi@studenti.unisa.it, Password123!, Password123!, matricola",
            "Nicola, Verdi, 05121,     n.verdi@studenti.unisa.it, Password123!, Password123!, matricola",
            "Nicola, Verdi, 0512109999, n.verdi@gmail.com,        Password123!, Password123!, email",
            "Nicola, Verdi, 0512109999, n.verdi@studenti.unisa.it, corta,       corta,        password",
            "Nicola, Verdi, 0512109999, n.verdi@studenti.unisa.it, Password123!, Password124!, confermaPassword"
    })
    void datiNonValidiVengonoRifiutati(String nome, String cognome, String matricola, String email,
                                       String password, String conferma, String campoAtteso) {

        RegistrazioneNonValidaException errore = assertThrows(RegistrazioneNonValidaException.class,
                () -> registrazioneService.registraStudente(nome, cognome, matricola, email, password, conferma));

        assertEquals(campoAtteso, errore.getCampo());
        verify(studenteDAO, never()).save(any());
    }

    @Test
    void emailGiaRegistrataVieneRifiutata() {
        when(utenteDAO.existsByEmail("m.rossi@studenti.unisa.it")).thenReturn(true);

        RegistrazioneNonValidaException errore = assertThrows(RegistrazioneNonValidaException.class,
                () -> registrazioneService.registraStudente("Mario", "Rossi", "0512109999",
                        "m.rossi@studenti.unisa.it", "Password123!", "Password123!"));

        assertEquals("email", errore.getCampo());
        verify(studenteDAO, never()).save(any());
    }

    @Test
    void matricolaGiaRegistrataVieneRifiutata() {
        when(utenteDAO.existsByEmail("n.verdi@studenti.unisa.it")).thenReturn(false);
        when(utenteDAO.existsByMatricola("0512105432")).thenReturn(true);

        RegistrazioneNonValidaException errore = assertThrows(RegistrazioneNonValidaException.class,
                () -> registrazioneService.registraStudente("Nicola", "Verdi", "0512105432",
                        "n.verdi@studenti.unisa.it", "Password123!", "Password123!"));

        assertEquals("matricola", errore.getCampo());
        verify(studenteDAO, never()).save(any());
    }
}