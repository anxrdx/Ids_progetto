package it.unisa.studydesk.dao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import it.unisa.studydesk.model.Prenotazione;
import it.unisa.studydesk.model.StatoPrenotazione;

/** Accesso alla tabella prenotazione. */
public interface PrenotazioneDAO extends JpaRepository<Prenotazione, Integer> {

    /**
     * Vero se la postazione ha già una prenotazione, in uno degli stati indicati,
     * che si sovrappone alla fascia oraria (UC_GP_1, flusso 4.a).
     * Due fasce si sovrappongono se ciascuna inizia prima che l'altra finisca.
     */
    @Query("""
            select case when count(p) > 0 then true else false end
            from Prenotazione p
            where p.postazione.idPostazione = :idPostazione
              and p.data = :data
              and p.stato in :stati
              and p.oraInizio < :oraFine
              and p.oraFine > :oraInizio
            """)
    boolean esisteSovrapposizionePostazione(@Param("idPostazione") Integer idPostazione,
                                            @Param("data") LocalDate data,
                                            @Param("oraInizio") LocalTime oraInizio,
                                            @Param("oraFine") LocalTime oraFine,
                                            @Param("stati") Collection<StatoPrenotazione> stati);

    /**
     * Vero se lo studente ha già una prenotazione, in uno degli stati indicati,
     * che si sovrappone alla fascia oraria (UC_GP_1, flusso 4.b).
     */
    @Query("""
            select case when count(p) > 0 then true else false end
            from Prenotazione p
            where p.studente.idUtente = :idStudente
              and p.data = :data
              and p.stato in :stati
              and p.oraInizio < :oraFine
              and p.oraFine > :oraInizio
            """)
    boolean esisteSovrapposizioneStudente(@Param("idStudente") Integer idStudente,
                                          @Param("data") LocalDate data,
                                          @Param("oraInizio") LocalTime oraInizio,
                                          @Param("oraFine") LocalTime oraFine,
                                          @Param("stati") Collection<StatoPrenotazione> stati);

    /**
     * Numero di postazioni dell'aula occupate nella fascia oraria: postazioni con almeno una
     * prenotazione, in uno degli stati indicati, che si sovrappone alla fascia (ricerca aule, MU_3).
     */
    @Query("""
            select count(distinct p.postazione.idPostazione)
            from Prenotazione p
            where p.postazione.aula.idAula = :idAula
              and p.data = :data
              and p.stato in :stati
              and p.oraInizio < :oraFine
              and p.oraFine > :oraInizio
            """)
    long contaPostazioniOccupate(@Param("idAula") Integer idAula,
                                 @Param("data") LocalDate data,
                                 @Param("oraInizio") LocalTime oraInizio,
                                 @Param("oraFine") LocalTime oraFine,
                                 @Param("stati") Collection<StatoPrenotazione> stati);

    /**
     * Id delle postazioni dell'aula occupate nella fascia oraria: servono alla piantina (MU_4)
     * per mostrare ogni postazione come "Libera" o "Occupata".
     */
    @Query("""
            select distinct p.postazione.idPostazione
            from Prenotazione p
            where p.postazione.aula.idAula = :idAula
              and p.data = :data
              and p.stato in :stati
              and p.oraInizio < :oraFine
              and p.oraFine > :oraInizio
            """)
    List<Integer> trovaPostazioniOccupate(@Param("idAula") Integer idAula,
                                          @Param("data") LocalDate data,
                                          @Param("oraInizio") LocalTime oraInizio,
                                          @Param("oraFine") LocalTime oraFine,
                                          @Param("stati") Collection<StatoPrenotazione> stati);

    /**
     * Prenotazioni dello studente, in uno degli stati indicati, che si sovrappongono alla fascia oraria.
     * Serve a mostrare la prenotazione già esistente (UC_GP_1, flusso 4.b).
     * "join fetch" carica insieme postazione e aula, così il messaggio può indicarle.
     */
    @Query("""
            select p
            from Prenotazione p
              join fetch p.postazione po
              join fetch po.aula
            where p.studente.idUtente = :idStudente
              and p.data = :data
              and p.stato in :stati
              and p.oraInizio < :oraFine
              and p.oraFine > :oraInizio
            order by p.oraInizio
            """)
    List<Prenotazione> trovaSovrapposteStudente(@Param("idStudente") Integer idStudente,
                                                @Param("data") LocalDate data,
                                                @Param("oraInizio") LocalTime oraInizio,
                                                @Param("oraFine") LocalTime oraFine,
                                                @Param("stati") Collection<StatoPrenotazione> stati);

    /** Prenotazioni di uno studente, dalla più recente: "Le mie prenotazioni" (MU_5, RF_GP_3). */
    List<Prenotazione> findByStudenteIdUtenteOrderByDataDescOraInizioDesc(Integer idStudente);

    /** Prenotazioni di un'aula in una data, negli stati indicati: piantina (MU_4) e chiusura di un'aula. */
    List<Prenotazione> findByPostazioneAulaIdAulaAndDataAndStatoIn(Integer idAula, LocalDate data,
                                                                   Collection<StatoPrenotazione> stati);

    /** Prenotazioni nello stato indicato con scadenza del check-in già passata (Scheduler, RNF_P_2). */
    List<Prenotazione> findByStatoAndScadenzaCheckInBefore(StatoPrenotazione stato, LocalDateTime istante);

    /**
     * Aggiornamento condizionale dello stato (SDD, sottosistema Prenotazioni): cambia lo stato
     * solo se la prenotazione si trova ancora nello stato atteso, es. "In attesa di check-in".
     *
     * <p>Così disdetta, check-in e Scheduler non si pestano i piedi: se due di loro arrivano
     * nello stesso istante sulla stessa prenotazione, il primo la aggiorna e il secondo trova
     * uno stato diverso e non cambia nulla.</p>
     *
     * @return 1 se la prenotazione è stata aggiornata, 0 se non era più nello stato atteso
     */
    @Modifying
    @Query("""
            update Prenotazione p
            set p.stato = :nuovoStato
            where p.idPrenotazione = :idPrenotazione
              and p.stato = :statoAtteso
            """)
    int aggiornaStatoSe(@Param("idPrenotazione") Integer idPrenotazione,
                        @Param("statoAtteso") StatoPrenotazione statoAtteso,
                        @Param("nuovoStato") StatoPrenotazione nuovoStato);


    /** Vero se almeno una postazione dell'aula ha prenotazioni, di qualsiasi stato (eliminazione di un'aula, SDD). */
    boolean existsByPostazioneAulaIdAula(Integer idAula);

    /**
     * Vero se una postazione dell'aula con numero maggiore di quello indicato ha prenotazioni
     * (riduzione del numero di postazioni, SDD).
     */
    boolean existsByPostazioneAulaIdAulaAndPostazioneNumeroGreaterThan(Integer idAula, int numero);
}
