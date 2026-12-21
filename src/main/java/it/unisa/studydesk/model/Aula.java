package it.unisa.studydesk.model;

import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Aula studio (tabella aula). Lo stato Aperta/Chiusa non è salvato: è derivato
 * dall'esistenza di una Chiusura per la data richiesta.
 */
@Entity
@Table(name = "aula")
public class Aula {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_aula")
    private Integer idAula;

    @Column(name = "nome", nullable = false, unique = true, length = 80)
    private String nome;

    @Column(name = "edificio", nullable = false, length = 50)
    private String edificio;

    @Column(name = "piano", nullable = false, length = 20)
    private String piano;

    @Column(name = "orario_apertura", nullable = false)
    private LocalTime orarioApertura;

    @Column(name = "orario_chiusura", nullable = false)
    private LocalTime orarioChiusura;

    @Column(name = "numero_postazioni", nullable = false)
    private int numeroPostazioni;

    /** Richiesto da JPA. */
    protected Aula() {
    }

    public Aula(String nome, String edificio, String piano, LocalTime orarioApertura,
                LocalTime orarioChiusura, int numeroPostazioni) {
        this.nome = nome;
        this.edificio = edificio;
        this.piano = piano;
        this.orarioApertura = orarioApertura;
        this.orarioChiusura = orarioChiusura;
        this.numeroPostazioni = numeroPostazioni;
    }

    public Integer getIdAula() {
        return idAula;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEdificio() {
        return edificio;
    }

    public void setEdificio(String edificio) {
        this.edificio = edificio;
    }

    public String getPiano() {
        return piano;
    }

    public void setPiano(String piano) {
        this.piano = piano;
    }

    public LocalTime getOrarioApertura() {
        return orarioApertura;
    }

    public void setOrarioApertura(LocalTime orarioApertura) {
        this.orarioApertura = orarioApertura;
    }

    public LocalTime getOrarioChiusura() {
        return orarioChiusura;
    }

    public void setOrarioChiusura(LocalTime orarioChiusura) {
        this.orarioChiusura = orarioChiusura;
    }

    public int getNumeroPostazioni() {
        return numeroPostazioni;
    }

    public void setNumeroPostazioni(int numeroPostazioni) {
        this.numeroPostazioni = numeroPostazioni;
    }
}
