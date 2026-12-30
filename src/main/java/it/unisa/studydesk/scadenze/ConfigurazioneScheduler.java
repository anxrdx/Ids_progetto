package it.unisa.studydesk.scadenze;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Accende lo scheduling di Spring (SDD, sottosistema Scadenze e No-show): senza
 * {@code @EnableScheduling} i metodi {@code @Scheduled} non verrebbero mai eseguiti.
 *
 * <p>Proprietario: Manuel Picarella.</p>
 */
@Configuration
@EnableScheduling
public class ConfigurazioneScheduler {
}
