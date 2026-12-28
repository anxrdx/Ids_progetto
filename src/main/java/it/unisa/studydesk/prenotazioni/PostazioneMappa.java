package it.unisa.studydesk.prenotazioni;

/**
 * Una postazione come appare nella piantina (MU_4): numero e se è libera nella fascia oraria.
 *
 * @param idPostazione identificativo, inviato quando lo studente sceglie la postazione
 * @param numero       numero mostrato, es. 9 diventa "Postazione 09"
 * @param libera       vero se nessuna prenotazione attiva occupa la postazione nella fascia
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
public record PostazioneMappa(Integer idPostazione, int numero, boolean libera) {

    /** Il numero a due cifre, come nel mock-up: 9 → "09". */
    public String numeroDueCifre() {
        return String.format("%02d", numero);
    }
}
