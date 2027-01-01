package it.unisa.studydesk.aule;

import it.unisa.studydesk.model.Aula;

/**
 * Una riga della tabella di Gestione aule (MU_6): l'aula e il suo stato di oggi,
 * "Chiusa" se ha una chiusura nella data odierna, altrimenti "Aperta" (RF_GA_1).
 *
 * <p>Proprietaria: Giulia Nazzecone. RF_GA_1: Andrea Zottoli.</p>
 */
public record AulaGestione(Aula aula, boolean chiusaOggi) {
}