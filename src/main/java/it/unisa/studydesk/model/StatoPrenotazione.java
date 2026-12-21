package it.unisa.studydesk.model;

import java.util.EnumSet;
import java.util.Set;

/** Stati di una prenotazione. Il valore testuale è quello salvato nel database. */
public enum StatoPrenotazione {
    IN_ATTESA_DI_CHECK_IN("In attesa di check-in"),
    CONFERMATA("Confermata"),
    SCADUTA("Scaduta"),
    ANNULLATA("Annullata");

    /** Stati in cui una prenotazione occupa la postazione (SDD, postazione occupata). */
    public static final Set<StatoPrenotazione> ATTIVE = EnumSet.of(IN_ATTESA_DI_CHECK_IN, CONFERMATA);

    private final String valore;

    StatoPrenotazione(String valore) {
        this.valore = valore;
    }

    public String getValore() {
        return valore;
    }

    public static StatoPrenotazione fromValore(String valore) {
        for (StatoPrenotazione s : values()) {
            if (s.valore.equals(valore)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Stato prenotazione sconosciuto: " + valore);
    }
}
