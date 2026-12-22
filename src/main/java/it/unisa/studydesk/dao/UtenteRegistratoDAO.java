package it.unisa.studydesk.dao;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.studydesk.model.UtenteRegistrato;

/** Accesso alla tabella utente_registrato (tutti i ruoli). */
public interface UtenteRegistratoDAO extends JpaRepository<UtenteRegistrato, Integer> {

    /** Utente con l'e-mail indicata: serve al login. */
    Optional<UtenteRegistrato> findByEmail(String email);

    /** Serve alla registrazione: l'e-mail deve essere unica. */
    boolean existsByEmail(String email);

    /** Serve alla registrazione: la matricola deve essere unica. */
    boolean existsByMatricola(String matricola);
}
