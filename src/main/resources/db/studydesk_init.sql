CREATE DATABASE IF NOT EXISTS studydesk;
USE studydesk;

-- =====================================================================
-- StudyDesk - Schema del database (MySQL 8)
-- Tabelle, vincoli e indici come nel dizionario dei dati dell'SDD
-- (sezione "Gestione dei dati persistenti").
-- Motore InnoDB: serve per chiavi esterne, transazioni e lock di riga.
-- =====================================================================

SET NAMES utf8mb4;

-- Eliminazione in ordine inverso rispetto alle dipendenze
DROP TABLE IF EXISTS prenotazione;
DROP TABLE IF EXISTS chiusura;
DROP TABLE IF EXISTS postazione;
DROP TABLE IF EXISTS aula;
DROP TABLE IF EXISTS studente;
DROP TABLE IF EXISTS utente_registrato;
DROP TABLE IF EXISTS regole_sistema;

-- ---------------------------------------------------------------------
-- utente_registrato: dati comuni a Studente, Gestore e Amministratore
-- ---------------------------------------------------------------------
CREATE TABLE utente_registrato (
    id_utente      INT           NOT NULL AUTO_INCREMENT,
    nome           VARCHAR(50)   NOT NULL,
    cognome        VARCHAR(50)   NOT NULL,
    matricola      VARCHAR(10)   NULL,
    email          VARCHAR(100)  NOT NULL,
    password_hash  VARCHAR(255)  NOT NULL,          -- hash BCrypt (RNF_A_3)
    ruolo          VARCHAR(15)   NOT NULL,
    stato          VARCHAR(12)   NOT NULL DEFAULT 'Attivo',
    CONSTRAINT pk_utente PRIMARY KEY (id_utente),
    CONSTRAINT uq_utente_matricola UNIQUE (matricola),
    CONSTRAINT uq_utente_email UNIQUE (email),
    CONSTRAINT chk_utente_ruolo
        CHECK (ruolo IN ('STUDENTE', 'GESTORE', 'AMMINISTRATORE')),
    CONSTRAINT chk_utente_stato
        CHECK (stato IN ('Attivo', 'Bloccato', 'Disattivato')),
    -- matricola obbligatoria per lo Studente, assente per gli altri ruoli
    CONSTRAINT chk_utente_matricola
        CHECK ((ruolo = 'STUDENTE' AND matricola IS NOT NULL)
            OR (ruolo <> 'STUDENTE' AND matricola IS NULL)),
    -- e-mail istituzionale per lo Studente (RF_GS_1)
    CONSTRAINT chk_utente_email_studente
        CHECK (ruolo <> 'STUDENTE' OR email LIKE '%@studenti.unisa.it')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- studente: attributi specifici dello Studente
-- ---------------------------------------------------------------------
CREATE TABLE studente (
    id_utente       INT       NOT NULL,
    numero_no_show  INT       NOT NULL DEFAULT 0,
    fine_blocco     DATETIME  NULL,                 -- valorizzato solo se bloccato
    CONSTRAINT pk_studente PRIMARY KEY (id_utente),
    CONSTRAINT fk_studente_utente FOREIGN KEY (id_utente)
        REFERENCES utente_registrato (id_utente)
        ON DELETE RESTRICT ON UPDATE CASCADE,       -- gli account si disattivano, non si eliminano
    CONSTRAINT chk_studente_no_show CHECK (numero_no_show >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- aula: aule studio (lo stato Aperta/Chiusa e' derivato dalle chiusure)
-- ---------------------------------------------------------------------
CREATE TABLE aula (
    id_aula            INT          NOT NULL AUTO_INCREMENT,
    nome               VARCHAR(80)  NOT NULL,
    edificio           VARCHAR(50)  NOT NULL,
    piano              VARCHAR(20)  NOT NULL,
    orario_apertura    TIME         NOT NULL,
    orario_chiusura    TIME         NOT NULL,
    numero_postazioni  INT          NOT NULL,
    CONSTRAINT pk_aula PRIMARY KEY (id_aula),
    CONSTRAINT uq_aula_nome UNIQUE (nome),
    CONSTRAINT chk_aula_orari CHECK (orario_chiusura > orario_apertura),
    CONSTRAINT chk_aula_postazioni CHECK (numero_postazioni > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- postazione: posti di ciascuna aula (composizione "contiene")
-- ---------------------------------------------------------------------
CREATE TABLE postazione (
    id_postazione  INT  NOT NULL AUTO_INCREMENT,
    id_aula        INT  NOT NULL,
    numero         INT  NOT NULL,
    CONSTRAINT pk_postazione PRIMARY KEY (id_postazione),
    CONSTRAINT uq_postazione_aula_numero UNIQUE (id_aula, numero),
    CONSTRAINT fk_postazione_aula FOREIGN KEY (id_aula)
        REFERENCES aula (id_aula)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_postazione_numero CHECK (numero > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- prenotazione: prenotazioni delle postazioni
-- ---------------------------------------------------------------------
CREATE TABLE prenotazione (
    id_prenotazione    INT          NOT NULL AUTO_INCREMENT,
    id_studente        INT          NOT NULL,
    id_postazione      INT          NOT NULL,
    data               DATE         NOT NULL,
    ora_inizio         TIME         NOT NULL,
    ora_fine           TIME         NOT NULL,
    stato              VARCHAR(25)  NOT NULL DEFAULT 'In attesa di check-in',
    scadenza_check_in  DATETIME     NOT NULL,       -- inizio + tempo massimo per il check-in
    CONSTRAINT pk_prenotazione PRIMARY KEY (id_prenotazione),
    CONSTRAINT fk_prenotazione_studente FOREIGN KEY (id_studente)
        REFERENCES studente (id_utente)
        ON DELETE RESTRICT ON UPDATE CASCADE,       -- lo storico resta consultabile (RF_GP_3)
    CONSTRAINT fk_prenotazione_postazione FOREIGN KEY (id_postazione)
        REFERENCES postazione (id_postazione)
        ON DELETE RESTRICT ON UPDATE CASCADE,       -- un'aula con prenotazioni non si elimina
    CONSTRAINT chk_prenotazione_orari CHECK (ora_fine > ora_inizio),
    CONSTRAINT chk_prenotazione_stato
        CHECK (stato IN ('In attesa di check-in', 'Confermata', 'Scaduta', 'Annullata'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Indice per lo Scheduler delle scadenze (RNF_P_2)
CREATE INDEX idx_prenotazione_stato_scadenza
    ON prenotazione (stato, scadenza_check_in);
-- Indici per le verifiche di sovrapposizione (UC_GP_1, flussi 4.a e 4.b)
CREATE INDEX idx_prenotazione_postazione_data
    ON prenotazione (id_postazione, data);
CREATE INDEX idx_prenotazione_studente_data
    ON prenotazione (id_studente, data);

-- ---------------------------------------------------------------------
-- chiusura: chiusure programmate delle aule (composizione "ha")
-- ---------------------------------------------------------------------
CREATE TABLE chiusura (
    id_chiusura  INT           NOT NULL AUTO_INCREMENT,
    id_aula      INT           NOT NULL,
    data         DATE          NOT NULL,
    motivo       VARCHAR(255)  NOT NULL,
    CONSTRAINT pk_chiusura PRIMARY KEY (id_chiusura),
    CONSTRAINT uq_chiusura_aula_data UNIQUE (id_aula, data),   -- UC_GA_1, flusso 4.c
    CONSTRAINT fk_chiusura_aula FOREIGN KEY (id_aula)
        REFERENCES aula (id_aula)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------------------------------------------------------------------
-- regole_sistema: unica istanza dei parametri (UC_GS_1, RNF_OP_1)
-- ---------------------------------------------------------------------
CREATE TABLE regole_sistema (
    id_regole              INT  NOT NULL,
    durata_massima         INT  NOT NULL DEFAULT 4,    -- ore
    tempo_check_in         INT  NOT NULL DEFAULT 15,   -- minuti
    numero_no_show_blocco  INT  NOT NULL DEFAULT 3,
    durata_blocco          INT  NOT NULL DEFAULT 7,    -- giorni
    CONSTRAINT pk_regole PRIMARY KEY (id_regole),
    CONSTRAINT chk_regole_unica CHECK (id_regole = 1),
    CONSTRAINT chk_regole_durata CHECK (durata_massima BETWEEN 1 AND 12),
    CONSTRAINT chk_regole_check_in CHECK (tempo_check_in BETWEEN 5 AND 60),
    CONSTRAINT chk_regole_no_show CHECK (numero_no_show_blocco BETWEEN 1 AND 10),
    CONSTRAINT chk_regole_blocco CHECK (durata_blocco BETWEEN 1 AND 30)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
-- Riga unica delle regole di sistema con i valori iniziali
INSERT INTO regole_sistema (id_regole) VALUES (1);
