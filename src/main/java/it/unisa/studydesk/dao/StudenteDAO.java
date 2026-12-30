package it.unisa.studydesk.dao;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import it.unisa.studydesk.model.StatoUtente;
import it.unisa.studydesk.model.Studente;

/** Accesso alla tabella studente. */
public interface StudenteDAO extends JpaRepository<Studente, Integer> {

    /**
     * Legge lo studente bloccando la sua riga fino alla fine della transazione
     * (SELECT ... FOR UPDATE). Usato da PrenotazioneService.prenota per la verifica
     * di sovrapposizione (UC_GP_1, flusso 4.b; SDD, controllo della concorrenza).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Studente s where s.idUtente = :idStudente")
    Optional<Studente> findByIdPerAggiornamento(@Param("idStudente") Integer idStudente);

    /**
     * Come findByIdPerAggiornamento, ma cerca lo studente per e-mail: è il dato che il login
     * mette a disposizione del Controller (Authentication.getName()).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Studente s where s.email = :email")
    Optional<Studente> findByEmailPerAggiornamento(@Param("email") String email);

    /** Lo studente con l'e-mail indicata, senza lock: pagina "Le mie prenotazioni" (MU_5). */
    Optional<Studente> findByEmail(String email);

    /** Studenti bloccati il cui blocco è terminato prima dell'istante indicato (Scheduler). */
    List<Studente> findByStatoAndFineBloccoBefore(StatoUtente stato, LocalDateTime istante);
}
