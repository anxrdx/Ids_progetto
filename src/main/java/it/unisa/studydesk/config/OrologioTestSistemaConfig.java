package it.unisa.studydesk.config;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

/**
 * Orologio fermo per i test di sistema (Test Plan, materiale per il testing): con il profilo
 * "sistema" attivo l'applicazione crede che siano sempre le 09:00 di lunedì 16/11/2026, come
 * richiesto dalle pre-condizioni del TCS.
 *
 * <p>Si attiva avviando l'applicazione con i profili {@code dev,sistema}, ad esempio con l'opzione
 * {@code -Dspring.profiles.active=dev,sistema}. Senza il profilo "sistema" questa classe è ignorata
 * e vale l'orologio reale di ClockConfig.</p>
 *
 * <p>Proprietario: Manuel Picarella (aggiunta per i test di sistema; ClockConfig resta di Andrea Zottoli).</p>
 */
@Configuration
@Profile("sistema")
public class OrologioTestSistemaConfig {

    private static final ZoneId ZONA = ZoneId.of("Europe/Rome");
    private static final LocalDateTime ADESSO = LocalDateTime.of(2026, 11, 16, 9, 0);

    /** @Primary: tra i due Clock (questo e quello di ClockConfig) Spring usa questo. */
    @Bean
    @Primary
    public Clock clockTestDiSistema() {
        return Clock.fixed(ADESSO.atZone(ZONA).toInstant(), ZONA);
    }
}
