package it.unisa.studydesk.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Orologio dell'applicazione. I Service ricevono il Clock per iniezione invece di
 * chiamare LocalDateTime.now(), così nei test l'orario è fissato al 16/11/2026 09:00
 * come previsto dal Test Plan (Clock.fixed).
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Europe/Rome"));
    }
}
