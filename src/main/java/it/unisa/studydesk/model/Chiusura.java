package it.unisa.studydesk.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Chiusura programmata di un'aula in una data (tabella chiusura). Al massimo una per aula e data. */
@Entity
@Table(name = "chiusura")
public class Chiusura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_chiusura")
    private Integer idChiusura;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_aula", nullable = false)
    private Aula aula;

    @Column(name = "data", nullable = false)
    private LocalDate data;

    @Column(name = "motivo", nullable = false, length = 255)
    private String motivo;

    /** Richiesto da JPA. */
    protected Chiusura() {
    }

    public Chiusura(Aula aula, LocalDate data, String motivo) {
        this.aula = aula;
        this.data = data;
        this.motivo = motivo;
    }

    public Integer getIdChiusura() {
        return idChiusura;
    }

    public Aula getAula() {
        return aula;
    }

    public LocalDate getData() {
        return data;
    }

    public String getMotivo() {
        return motivo;
    }
}
