package it.unisa.studydesk.prenotazioni;

import java.time.LocalTime;

/**
 * Una "scheda" della pagina Cerca aule (MU_3): i dati di un'aula da mostrare allo studente
 * per la data e la fascia oraria cercate (RF_GP_1, RF_GA_4).
 *
 * <p>È un record: una classe che serve solo a trasportare dati. Java crea da solo
 * costruttore e metodi di lettura (nome(), postiLiberi(), ...).</p>
 *
 * @param idAula          identificativo dell'aula, serve al pulsante "Vedi postazioni"
 * @param nome            nome dell'aula
 * @param edificio        edificio dell'aula
 * @param piano           piano dell'aula
 * @param orarioApertura  ora di apertura dell'aula
 * @param orarioChiusura  ora di chiusura dell'aula
 * @param postiTotali     numero di postazioni dell'aula
 * @param postiLiberi     postazioni libere nella fascia oraria (0 se l'aula è chiusa)
 * @param chiusa          vero se l'aula è chiusa nella data cercata
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
public record AulaDisponibile(
        Integer idAula,
        String nome,
        String edificio,
        String piano,
        LocalTime orarioApertura,
        LocalTime orarioChiusura,
        int postiTotali,
        int postiLiberi,
        boolean chiusa) {

    /** Vero se lo studente può aprire la piantina: l'aula è aperta e ha almeno un posto libero. */
    public boolean prenotabile() {
        return !chiusa && postiLiberi > 0;
    }
}
