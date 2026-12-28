package it.unisa.studydesk.config;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Orologio fisso per i test: 16/11/2026 alle 09:00 (Europe/Rome), come stabilito nel Test Plan.
 *
 * <ul>
 *   <li>Test di unità (Mockito): passare {@link #CLOCK_FISSO} al costruttore del Service.</li>
 *   <li>Test con contesto Spring (@SpringBootTest): aggiungere {@code @Import(TestClockConfig.class)},
 *       così il Clock fisso sostituisce quello di ClockConfig.</li>
 * </ul>
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@TestConfiguration
public class TestClockConfig {

    public static final ZoneId ZONA = ZoneId.of("Europe/Rome");

    /** Istante "adesso" di tutti i test. */
    public static final LocalDateTime ADESSO = LocalDateTime.of(2026, 11, 16, 9, 0);

    public static final Clock CLOCK_FISSO = Clock.fixed(ADESSO.atZone(ZONA).toInstant(), ZONA);

    @Bean
    @Primary
    public Clock clockDiTest() {
        return CLOCK_FISSO;
    }
}