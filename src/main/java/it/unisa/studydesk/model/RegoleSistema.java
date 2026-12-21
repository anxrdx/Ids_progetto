package it.unisa.studydesk.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Regole di sistema (tabella regole_sistema): esiste un'unica riga, con id_regole = 1. */
@Entity
@Table(name = "regole_sistema")
public class RegoleSistema {

    /** Identificativo dell'unica riga delle regole. */
    public static final int ID_UNICO = 1;

    @Id
    @Column(name = "id_regole")
    private Integer idRegole;

    /** Durata massima di una prenotazione, in ore. */
    @Column(name = "durata_massima", nullable = false)
    private int durataMassima;

    /** Tempo massimo per il check-in, in minuti. */
    @Column(name = "tempo_check_in", nullable = false)
    private int tempoCheckIn;

    /** Numero di no-show che provoca il blocco. */
    @Column(name = "numero_no_show_blocco", nullable = false)
    private int numeroNoShowBlocco;

    /** Durata del blocco, in giorni. */
    @Column(name = "durata_blocco", nullable = false)
    private int durataBlocco;

    /** Richiesto da JPA. */
    protected RegoleSistema() {
    }

    public Integer getIdRegole() {
        return idRegole;
    }

    public int getDurataMassima() {
        return durataMassima;
    }

    public void setDurataMassima(int durataMassima) {
        this.durataMassima = durataMassima;
    }

    public int getTempoCheckIn() {
        return tempoCheckIn;
    }

    public void setTempoCheckIn(int tempoCheckIn) {
        this.tempoCheckIn = tempoCheckIn;
    }

    public int getNumeroNoShowBlocco() {
        return numeroNoShowBlocco;
    }

    public void setNumeroNoShowBlocco(int numeroNoShowBlocco) {
        this.numeroNoShowBlocco = numeroNoShowBlocco;
    }

    public int getDurataBlocco() {
        return durataBlocco;
    }

    public void setDurataBlocco(int durataBlocco) {
        this.durataBlocco = durataBlocco;
    }
}
