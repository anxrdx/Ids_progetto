package it.unisa.studydesk.registrazione;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.studydesk.dao.StudenteDAO;
import it.unisa.studydesk.dao.UtenteDAO;
import it.unisa.studydesk.model.Studente;

/**
 * Facade del sottosistema (pattern Facade, ODD): registrazione di uno Studente con verifica di dominio e-mail, password e unicità.
 *
 * <p>Come descritto nell'SDD (sottosistema Registrazione): verifica il dominio @studenti.unisa.it,
 * la lunghezza minima della password di 8 caratteri, la coincidenza tra password e conferma e
 * l'unicità di e-mail e matricola; calcola l'hash della password con BCrypt (RNF_A_3) e salva,
 * in un'unica transazione, l'utente con ruolo Studente e stato "Attivo" e lo studente con
 * contatore di no-show pari a zero.</p>
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Service
public class RegistrazioneService {

    static final String DOMINIO_STUDENTI = "@studenti.unisa.it";
    static final int LUNGHEZZA_MINIMA_PASSWORD = 8;

    private final UtenteDAO utenteDAO;
    private final StudenteDAO studenteDAO;
    private final PasswordEncoder passwordEncoder;

    public RegistrazioneService(UtenteDAO utenteDAO, StudenteDAO studenteDAO, PasswordEncoder passwordEncoder) {
        this.utenteDAO = utenteDAO;
        this.studenteDAO = studenteDAO;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registra un nuovo studente (RF_GS_1). I campi sono controllati nell'ordine del form;
     * al primo errore viene lanciata RegistrazioneNonValidaException e nessun dato viene salvato.
     */
    @Transactional
    public Studente registraStudente(String nome, String cognome, String matricola, String email,
                                     String password, String confermaPassword) {

        verificaCompilato("nome", "Nome", nome);
        verificaCompilato("cognome", "Cognome", cognome);
        verificaCompilato("matricola", "Matricola", matricola);
        verificaCompilato("email", "Email istituzionale", email);
        verificaCompilato("password", "Password", password);
        verificaCompilato("confermaPassword", "Conferma password", confermaPassword);

        String nomePulito = nome.trim();
        String cognomePulito = cognome.trim();
        String matricolaPulita = matricola.trim();
        String emailPulita = email.trim().toLowerCase(Locale.ROOT);

        if (nomePulito.length() > 50) {
            throw new RegistrazioneNonValidaException("nome", "Il nome non può superare 50 caratteri.");
        }
        if (cognomePulito.length() > 50) {
            throw new RegistrazioneNonValidaException("cognome", "Il cognome non può superare 50 caratteri.");
        }
        if (!matricolaPulita.matches("\\d{10}")) {
            throw new RegistrazioneNonValidaException("matricola",
                    "La matricola deve essere composta da 10 cifre.");
        }
        if (!emailPulita.endsWith(DOMINIO_STUDENTI) || emailPulita.length() == DOMINIO_STUDENTI.length()
                || emailPulita.length() > 100) {
            throw new RegistrazioneNonValidaException("email",
                    "L'e-mail deve essere quella istituzionale con dominio " + DOMINIO_STUDENTI + ".");
        }
        if (password.length() < LUNGHEZZA_MINIMA_PASSWORD) {
            throw new RegistrazioneNonValidaException("password",
                    "La password deve contenere almeno " + LUNGHEZZA_MINIMA_PASSWORD + " caratteri.");
        }
        if (!password.equals(confermaPassword)) {
            throw new RegistrazioneNonValidaException("confermaPassword", "Le password non coincidono.");
        }
        if (utenteDAO.existsByEmail(emailPulita)) {
            throw new RegistrazioneNonValidaException("email", "Esiste già un account con questa e-mail.");
        }
        if (utenteDAO.existsByMatricola(matricolaPulita)) {
            throw new RegistrazioneNonValidaException("matricola", "Esiste già un account con questa matricola.");
        }

        Studente studente = new Studente(nomePulito, cognomePulito, matricolaPulita, emailPulita,
                passwordEncoder.encode(password));
        return studenteDAO.save(studente);
    }

    private void verificaCompilato(String campo, String etichetta, String valore) {
        if (valore == null || valore.isBlank()) {
            throw new RegistrazioneNonValidaException(campo, "Il campo “" + etichetta + "” non è compilato.");
        }
    }
}