package it.unisa.studydesk.autenticazione;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import it.unisa.studydesk.dao.UtenteDAO;
import it.unisa.studydesk.model.Ruolo;
import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;
import it.unisa.studydesk.model.UtenteRegistrato;

/** Test di unità di AutenticazioneService: il DAO è sostituito da un mock (Test Plan, testing di unità). */
@ExtendWith(MockitoExtension.class)
class AutenticazioneServiceTest {

    private static final String HASH = "$2a$10$hashDiProvaNonUsatoPerIlConfronto";

    @Mock
    private UtenteDAO utenteDAO;

    @InjectMocks
    private AutenticazioneService autenticazioneService;

    @Test
    void gestoreAttivoHaRuoloGestoreEPuoAccedere() {
        UtenteRegistrato giuseppe = new UtenteRegistrato("Giuseppe", "Esposito",
                "g.esposito@unisa.it", HASH, Ruolo.GESTORE);
        when(utenteDAO.findByEmail("g.esposito@unisa.it")).thenReturn(Optional.of(giuseppe));

        UserDetails utente = autenticazioneService.loadUserByUsername("g.esposito@unisa.it");

        assertEquals("g.esposito@unisa.it", utente.getUsername());
        assertEquals(HASH, utente.getPassword());
        assertTrue(utente.isEnabled());
        assertTrue(utente.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_GESTORE")));
    }

    @Test
    void accountDisattivatoNonPuoAccedere() {
        Studente chiara = new Studente("Chiara", "Vivaldi", "0512102811",
                "c.vivaldi1@studenti.unisa.it", HASH);
        chiara.setStato(StatoUtente.DISATTIVATO);
        when(utenteDAO.findByEmail("c.vivaldi1@studenti.unisa.it")).thenReturn(Optional.of(chiara));

        UserDetails utente = autenticazioneService.loadUserByUsername("c.vivaldi1@studenti.unisa.it");

        assertFalse(utente.isEnabled());
    }

    @Test
    void studenteBloccatoPuoAccedere() {
        Studente luca = new Studente("Luca", "De Rosa", "0512103890",
                "l.derosa@studenti.unisa.it", HASH);
        luca.setStato(StatoUtente.BLOCCATO);
        when(utenteDAO.findByEmail("l.derosa@studenti.unisa.it")).thenReturn(Optional.of(luca));

        UserDetails utente = autenticazioneService.loadUserByUsername("l.derosa@studenti.unisa.it");

        assertTrue(utente.isEnabled());
        assertTrue(utente.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENTE")));
    }

    @Test
    void emailInesistenteVieneRifiutata() {
        when(utenteDAO.findByEmail("nessuno@unisa.it")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> autenticazioneService.loadUserByUsername("nessuno@unisa.it"));
    }
}