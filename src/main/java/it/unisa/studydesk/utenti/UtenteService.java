package it.unisa.studydesk.utenti;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.StudenteDAO;
import it.unisa.studydesk.dao.UtenteDAO;
import it.unisa.studydesk.model.Ruolo;
import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;
import it.unisa.studydesk.model.UtenteRegistrato;
import it.unisa.studydesk.regole.RegoleSistemaService;

/**
 * Facade del sottosistema (pattern Facade, ODD): ricerca degli utenti, creazione dell'account di un Gestore, sblocco e disattivazione.
 *
 * <p>Come descritto nell'SDD (sottosistema Gestione Utenti): la creazione dell'account di un Gestore
 * richiede nome, cognome, e-mail e password, senza matricola; lo sblocco aggiorna in un'unica
 * transazione lo stato dell'utente e il contatore di no-show dello studente; la disattivazione non
 * elimina i dati dell'account, per preservare le prenotazioni storiche, e un account disattivato
 * non accede più al sistema (RF_GS_2).</p>
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Service
public class UtenteService {

    private static final int LUNGHEZZA_MINIMA_PASSWORD = 8;

    private final UtenteDAO utenteDAO;
    private final StudenteDAO studenteDAO;
    private final PasswordEncoder passwordEncoder;
    private final RegoleSistemaService regoleSistemaService;

    public UtenteService(UtenteDAO utenteDAO, StudenteDAO studenteDAO, PasswordEncoder passwordEncoder,
                         RegoleSistemaService regoleSistemaService) {
        this.utenteDAO = utenteDAO;
        this.studenteDAO = studenteDAO;
        this.passwordEncoder = passwordEncoder;
        this.regoleSistemaService = regoleSistemaService;
    }

    /**
     * Elenco degli utenti ordinato per cognome e nome. Se la ricerca è compilata, restituisce
     * gli utenti la cui matricola o il cui cognome contengono il testo cercato (RF_GS_3).
     */
    @Transactional(readOnly = true)
    public List<UtenteRegistrato> elencoUtenti(String ricerca) {
        List<UtenteRegistrato> utenti = utenteDAO.findAll(Sort.by("cognome", "nome"));
        if (ricerca == null || ricerca.isBlank()) {
            return utenti;
        }
        String testo = ricerca.trim().toLowerCase(Locale.ROOT);
        return utenti.stream()
                .filter(u -> (u.getMatricola() != null && u.getMatricola().contains(testo))
                        || u.getCognome().toLowerCase(Locale.ROOT).contains(testo))
                .toList();
    }

    /** Numero di no-show che provoca il blocco, per la colonna "No-show" di MU_8 ("2 su 3"). */
    @Transactional(readOnly = true)
    public int getSogliaNoShow() {
        return regoleSistemaService.getNumeroNoShowBlocco();
    }

    /** Sblocco di uno studente bloccato: torna "Attivo" e il contatore di no-show viene azzerato. */
    @Transactional
    public void sbloccaStudente(Integer idStudente) {
        Studente studente = studenteDAO.findByIdPerAggiornamento(idStudente)
                .orElseThrow(() -> new OperazioneUtenteNonValidaException(null, "Lo studente indicato non esiste."));
        if (studente.getStato() != StatoUtente.BLOCCATO) {
            throw new OperazioneUtenteNonValidaException(null, "Lo studente non è bloccato.");
        }
        studente.setStato(StatoUtente.ATTIVO);
        studente.setNumeroNoShow(0);
        studente.setFineBlocco(null);
        studenteDAO.save(studente);
    }

    /**
     * Disattivazione di un account. I dati restano nel database; l'account non può più accedere.
     * L'amministratore connesso non può disattivare il proprio account.
     */
    @Transactional
    public void disattivaAccount(Integer idUtente, String emailUtenteConnesso) {
        UtenteRegistrato utente = utenteDAO.findById(idUtente)
                .orElseThrow(() -> new OperazioneUtenteNonValidaException(null, "L'utente indicato non esiste."));
        if (utente.getEmail().equalsIgnoreCase(emailUtenteConnesso)) {
            throw new OperazioneUtenteNonValidaException(null, "Non puoi disattivare il tuo account.");
        }
        if (utente.getStato() == StatoUtente.DISATTIVATO) {
            throw new OperazioneUtenteNonValidaException(null, "L'account è già disattivato.");
        }
        utente.setStato(StatoUtente.DISATTIVATO);
        utenteDAO.save(utente);
    }

    /** Creazione dell'account di un Gestore: nome, cognome, e-mail e password, senza matricola. */
    @Transactional
    public UtenteRegistrato creaGestore(String nome, String cognome, String email, String password) {
        verificaCompilato("nome", "Nome", nome);
        verificaCompilato("cognome", "Cognome", cognome);
        verificaCompilato("email", "Email", email);
        verificaCompilato("password", "Password", password);

        String nomePulito = nome.trim();
        String cognomePulito = cognome.trim();
        String emailPulita = email.trim().toLowerCase(Locale.ROOT);

        if (nomePulito.length() > 50) {
            throw new OperazioneUtenteNonValidaException("nome", "Il nome non può superare 50 caratteri.");
        }
        if (cognomePulito.length() > 50) {
            throw new OperazioneUtenteNonValidaException("cognome", "Il cognome non può superare 50 caratteri.");
        }
        if (!emailPulita.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || emailPulita.length() > 100) {
            throw new OperazioneUtenteNonValidaException("email", "L'e-mail non è valida.");
        }
        if (password.length() < LUNGHEZZA_MINIMA_PASSWORD) {
            throw new OperazioneUtenteNonValidaException("password",
                    "La password deve contenere almeno " + LUNGHEZZA_MINIMA_PASSWORD + " caratteri.");
        }
        if (utenteDAO.existsByEmail(emailPulita)) {
            throw new OperazioneUtenteNonValidaException("email", "Esiste già un account con questa e-mail.");
        }

        UtenteRegistrato gestore = new UtenteRegistrato(nomePulito, cognomePulito, emailPulita,
                passwordEncoder.encode(password), Ruolo.GESTORE);
        return utenteDAO.save(gestore);
    }

    private void verificaCompilato(String campo, String etichetta, String valore) {
        if (valore == null || valore.isBlank()) {
            throw new OperazioneUtenteNonValidaException(campo, "Il campo “" + etichetta + "” non è compilato.");
        }
    }
}