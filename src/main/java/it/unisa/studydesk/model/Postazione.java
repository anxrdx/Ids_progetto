package it.unisa.studydesk.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Postazione di un'aula (tabella postazione). Il numero è unico all'interno della stessa aula. */
@Entity
@Table(name = "postazione")
public class Postazione {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_postazione")
    private Integer idPostazione;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_aula", nullable = false)
    private Aula aula;

    @Column(name = "numero", nullable = false)
    private int numero;

    /** Richiesto da JPA. */
    protected Postazione() {
    }

    public Postazione(Aula aula, int numero) {
        this.aula = aula;
        this.numero = numero;
    }

    public Integer getIdPostazione() {
        return idPostazione;
    }

    public Aula getAula() {
        return aula;
    }

    public int getNumero() {
        return numero;
    }
}
