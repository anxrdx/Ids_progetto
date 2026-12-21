package it.unisa.studydesk.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.studydesk.model.RegoleSistema;

/** Accesso alla tabella regole_sistema (un'unica riga: usare findById(RegoleSistema.ID_UNICO)). */
public interface RegoleSistemaDAO extends JpaRepository<RegoleSistema, Integer> {
}
