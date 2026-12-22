package it.unisa.studydesk.autenticazione;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.UtenteDAO;
import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.UtenteRegistrato;

/**
 * Facade del sottosistema (pattern Facade, ODD): login e logout degli utenti registrati, realizzati con Spring Security.
 *
 * <p>Spring Security chiama {@link #loadUserByUsername(String)} al login: l'utente viene letto dal database
 * tramite l'e-mail, la password inserita viene confrontata con l'hash BCrypt (RNF_A_3) e il ruolo
 * determina le pagine accessibili (RNF_A_1). Un account "Disattivato" non può accedere (RF_GS_2);
 * uno studente "Bloccato" accede, ma non può avviare una nuova prenotazione (entry condition di UC_GP_1).</p>
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Service
public class AutenticazioneService implements UserDetailsService {

    private final UtenteDAO utenteDAO;

    public AutenticazioneService(UtenteDAO utenteDAO) {
        this.utenteDAO = utenteDAO;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UtenteRegistrato utente = utenteDAO.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Nessun utente con e-mail " + email));

        return User.withUsername(utente.getEmail())
                .password(utente.getPasswordHash())
                .roles(utente.getRuolo().name())
                .disabled(utente.getStato() == StatoUtente.DISATTIVATO)
                .build();
    }
}