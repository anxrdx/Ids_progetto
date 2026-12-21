package it.unisa.studydesk.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Prenotazione di una postazione da parte di uno studente (tabella prenotazione). */
@Entity
@Table(name = "prenotazione")
public class Prenotazione {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_prenotazione")
    private Integer idPrenotazione;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_studente", nullable = false)
    private Studente studente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_postazione", nullable = false)
    private Postazione postazione;

    @Column(name = "data", nullable = false)
    private LocalDate data;

    @Column(name = "ora_inizio", nullable = false)
    private LocalTime oraInizio;

    @Column(name = "ora_fine", nullable = false)
    private LocalTime oraFine;

    @Column(name = "stato", nullable = false, length = 25)
    private StatoPrenotazione stato = StatoPrenotazione.IN_ATTESA_DI_CHECK_IN;

    /** Istante entro cui va fatto il check-in: inizio + tempo massimo previsto dalle regole. */
    @Column(name = "scadenza_check_in", nullable = false)
    private LocalDateTime scadenzaCheckIn;

    /** Richiesto da JPA. */
    protected Prenotazione() {
    }

    public Prenotazione(Studente studente, Postazione postazione, LocalDate data,
                        LocalTime oraInizio, LocalTime oraFine, LocalDateTime scadenzaCheckIn) {
        this.studente = studente;
        this.postazione = postazione;
        this.data = data;
        this.oraInizio = oraInizio;
        this.oraFine = oraFine;
        this.scadenzaCheckIn = scadenzaCheckIn;
    }

    public Integer getIdPrenotazione() {
        return idPrenotazione;
    }

    public Studente getStudente() {
        return studente;
    }

    public Postazione getPostazione() {
        return postazione;
    }

    public LocalDate getData() {
        return data;
    }

    public LocalTime getOraInizio() {
        return oraInizio;
    }

    public LocalTime getOraFine() {
        return oraFine;
    }

    public StatoPrenotazione getStato() {
        return stato;
    }

    public void setStato(StatoPrenotazione stato) {
        this.stato = stato;
    }

    public LocalDateTime getScadenzaCheckIn() {
        return scadenzaCheckIn;
    }
}
