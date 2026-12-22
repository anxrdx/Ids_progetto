package it.unisa.studydesk.dao;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.studydesk.model.Chiusura;

/** Accesso alla tabella chiusura. */
public interface ChiusuraDAO extends JpaRepository<Chiusura, Integer> {

    /** Vero se l'aula è chiusa nella data indicata (UC_GA_1, flusso 4.c; verifica aula aperta). */
    boolean existsByAulaIdAulaAndData(Integer idAula, LocalDate data);

    /** Chiusure programmate a partire dalla data indicata, in ordine di data (MU_7). */
    List<Chiusura> findByDataGreaterThanEqualOrderByDataAsc(LocalDate data);
}
