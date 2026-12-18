package it.unisa.studydesk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Filtro di autenticazione e autorizzazione (SDD, Application Tier).
 * Ogni area dell'applicazione è accessibile soltanto al ruolo corrispondente (RNF_A_1).
 *
 * <p>Proprietario: Andrea Zottoli.</p>
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/registrazione/**", "/error",
                                "/css/**", "/js/**", "/img/**").permitAll()
                        .requestMatchers("/prenotazioni/**").hasRole("STUDENTE")
                        .requestMatchers("/aule/**").hasRole("GESTORE")
                        .requestMatchers("/utenti/**", "/regole/**").hasRole("AMMINISTRATORE")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/", true)
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());
        return http.build();
    }

    /** Hash delle password con BCrypt (RNF_A_3). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Utenti di prova, uno per ruolo, attivi solo nel profilo dev.
     * Da rimuovere quando il login legge gli utenti dal database.
     */
    @Bean
    @Profile("dev")
    public UserDetailsService utentiDiProva(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("studente@studenti.unisa.it")
                        .password(encoder.encode("password")).roles("STUDENTE").build(),
                User.withUsername("gestore@unisa.it")
                        .password(encoder.encode("password")).roles("GESTORE").build(),
                User.withUsername("admin@unisa.it")
                        .password(encoder.encode("password")).roles("AMMINISTRATORE").build());
    }
}