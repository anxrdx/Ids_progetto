package it.unisa.studydesk.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.studydesk.model.Aula;

/** Accesso alla tabella aula. */
public interface AulaDAO extends JpaRepository<Aula, Integer> {

    /** Tutte le aule in ordine alfabetico. */
    List<Aula> findAllByOrderByNomeAsc();

    /** Il nome di un'aula deve essere unico. */
    boolean existsByNome(String nome);


    /** Vero se un'aula diversa da quella indicata ha già questo nome (modifica di un'aula, RF_GA_1). */
    boolean existsByNomeAndIdAulaNot(String nome, Integer idAula);
}
