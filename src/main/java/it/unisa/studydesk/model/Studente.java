package it.unisa.studydesk.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/** Studente: attributi specifici dello studente (tabella studente, collegata a utente_registrato). */
@Entity
@Table(name = "studente")
@PrimaryKeyJoinColumn(name = "id_utente")
public class Studente extends UtenteRegistrato {

    @Column(name = "numero_no_show", nullable = false)
    private int numeroNoShow;

    /** Data e ora di fine del blocco; valorizzata solo mentre lo studente è bloccato. */
    @Column(name = "fine_blocco")
    private LocalDateTime fineBlocco;

    /** Richiesto da JPA. */
    protected Studente() {
    }

    public Studente(String nome, String cognome, String matricola, String email, String passwordHash) {
        super(nome, cognome, matricola, email, passwordHash, Ruolo.STUDENTE);
    }

    public int getNumeroNoShow() {
        return numeroNoShow;
    }

    public void setNumeroNoShow(int numeroNoShow) {
        this.numeroNoShow = numeroNoShow;
    }

    public LocalDateTime getFineBlocco() {
        return fineBlocco;
    }

    public void setFineBlocco(LocalDateTime fineBlocco) {
        this.fineBlocco = fineBlocco;
    }
}
