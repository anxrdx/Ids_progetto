package it.unisa.studydesk.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

/**
 * Utente registrato: dati comuni a Studente, Gestore e Amministratore (tabella utente_registrato).
 * Gestore e Amministratore non hanno attributi propri: sono righe di questa tabella con il ruolo
 * corrispondente. Lo Studente ha in più la tabella studente (ereditarietà JOINED).
 */
@Entity
@Table(name = "utente_registrato")
@Inheritance(strategy = InheritanceType.JOINED)
public class UtenteRegistrato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_utente")
    private Integer idUtente;

    @Column(name = "nome", nullable = false, length = 50)
    private String nome;

    @Column(name = "cognome", nullable = false, length = 50)
    private String cognome;

    @Column(name = "matricola", unique = true, length = 10)
    private String matricola;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    /** Hash BCrypt della password (RNF_A_3): la password in chiaro non viene mai salvata. */
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "ruolo", nullable = false, length = 15)
    private Ruolo ruolo;

    @Column(name = "stato", nullable = false, length = 12)
    private StatoUtente stato = StatoUtente.ATTIVO;

    /** Richiesto da JPA. */
    protected UtenteRegistrato() {
    }

    /** Crea un Gestore o un Amministratore (senza matricola). */
    public UtenteRegistrato(String nome, String cognome, String email, String passwordHash, Ruolo ruolo) {
        this(nome, cognome, null, email, passwordHash, ruolo);
    }

    /** Usato da Studente, che ha anche la matricola. */
    protected UtenteRegistrato(String nome, String cognome, String matricola, String email,
                               String passwordHash, Ruolo ruolo) {
        this.nome = nome;
        this.cognome = cognome;
        this.matricola = matricola;
        this.email = email;
        this.passwordHash = passwordHash;
        this.ruolo = ruolo;
    }

    public Integer getIdUtente() {
        return idUtente;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCognome() {
        return cognome;
    }

    public void setCognome(String cognome) {
        this.cognome = cognome;
    }

    public String getMatricola() {
        return matricola;
    }

    public void setMatricola(String matricola) {
        this.matricola = matricola;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Ruolo getRuolo() {
        return ruolo;
    }

    public StatoUtente getStato() {
        return stato;
    }

    public void setStato(StatoUtente stato) {
        this.stato = stato;
    }
}
