package it.unisa.studydesk.model;

/** Stati di un utente registrato. Il valore testuale è quello salvato nel database. */
public enum StatoUtente {
    ATTIVO("Attivo"),
    BLOCCATO("Bloccato"),
    DISATTIVATO("Disattivato");

    private final String valore;

    StatoUtente(String valore) {
        this.valore = valore;
    }

    public String getValore() {
        return valore;
    }

    public static StatoUtente fromValore(String valore) {
        for (StatoUtente s : values()) {
            if (s.valore.equals(valore)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Stato utente sconosciuto: " + valore);
    }
}
