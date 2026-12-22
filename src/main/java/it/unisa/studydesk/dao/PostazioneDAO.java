package it.unisa.studydesk.dao;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import it.unisa.studydesk.model.Postazione;

/** Accesso alla tabella postazione. */
public interface PostazioneDAO extends JpaRepository<Postazione, Integer> {

    /** Postazioni di un'aula ordinate per numero: servono alla piantina (MU_4). */
    List<Postazione> findByAulaIdAulaOrderByNumeroAsc(Integer idAula);

    /**
     * Legge la postazione bloccando la sua riga fino alla fine della transazione
     * (SELECT ... FOR UPDATE), così due conferme sulla stessa postazione non avvengono
     * insieme (UC_GP_1, flusso 4.a; SDD, controllo della concorrenza).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Postazione p where p.idPostazione = :idPostazione")
    Optional<Postazione> findByIdPerAggiornamento(@Param("idPostazione") Integer idPostazione);
}
