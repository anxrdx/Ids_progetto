package it.unisa.studydesk.prenotazioni;

import java.util.List;

/**
 * I dati della pagina Prenota postazione (MU_4): l'aula e la sua piantina
 * per la data e la fascia oraria scelte.
 *
 * @param idAula      identificativo dell'aula
 * @param nome        nome dell'aula
 * @param edificio    edificio dell'aula
 * @param piano       piano dell'aula
 * @param chiusa      vero se l'aula è chiusa nella data scelta: in quel caso non si può prenotare
 * @param postazioni  tutte le postazioni dell'aula, ordinate per numero, ognuna libera o occupata
 * @param minutiCheckIn tempo massimo per il check-in (regole di sistema), mostrato nel promemoria
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
public record PiantinaAula(
        Integer idAula,
        String nome,
        String edificio,
        String piano,
        boolean chiusa,
        List<PostazioneMappa> postazioni,
        int minutiCheckIn) {

    /** Quante postazioni sono libere, es. "13 postazioni libere su 20 totali". */
    public long postiLiberi() {
        if (chiusa) {
            return 0;
        }
        return postazioni.stream().filter(PostazioneMappa::libera).count();
    }

    /** Numero totale di postazioni dell'aula. */
    public int postiTotali() {
        return postazioni.size();
    }

    /** La postazione con l'id indicato, oppure null se non è di quest'aula o non è libera. */
    public PostazioneMappa postazioneLibera(Integer idPostazione) {
        if (idPostazione == null || chiusa) {
            return null;
        }
        for (PostazioneMappa postazione : postazioni) {
            if (postazione.idPostazione().equals(idPostazione) && postazione.libera()) {
                return postazione;
            }
        }
        return null;
    }
}
