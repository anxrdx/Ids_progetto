-- =====================================================================
-- StudyDesk - Dati iniziali
-- Aule, postazioni, utenti e una chiusura, presi dai mock-up (MU_6, MU_8) e dal Test Plan.
-- Eseguire dopo studydesk_init.sql.
-- Password di tutti gli account di prova: Password123!
-- =====================================================================

USE studydesk;
SET NAMES utf8mb4;

-- (La riga di regole_sistema è inserita da studydesk_init.sql.)

-- Aule (MU_6: Gestione aule)
INSERT INTO aula (nome, edificio, piano, orario_apertura, orario_chiusura, numero_postazioni) VALUES
    ('Aula Studio Falcone e Borsellino',        'D2', '1',     '08:30:00', '19:30:00', 20),
    ('Biblioteca Scientifica – Sala Studio A',  'F',  'Terra', '09:00:00', '18:00:00', 40),
    ('Aula Studio Informatica',                 'F2', '2',     '08:30:00', '20:00:00', 30),
    ('Aula Studio Umanistica',                  'C1', 'Terra', '09:00:00', '17:00:00', 35),
    ('Aula Studio Ingegneria',                  'E1', '1',     '10:00:00', '19:00:00', 25);

-- Postazioni: da 1 a numero_postazioni per ogni aula
INSERT INTO postazione (id_aula, numero)
SELECT a.id_aula, n.num
FROM aula a
JOIN (
    SELECT d1.d * 10 + d0.d + 1 AS num
    FROM (SELECT 0 AS d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
          UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) d0
    CROSS JOIN
         (SELECT 0 AS d UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3
          UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7
          UNION ALL SELECT 8 UNION ALL SELECT 9) d1
) n ON n.num <= a.numero_postazioni
ORDER BY a.id_aula, n.num;

-- Utenti (scenari, test case e MU_8: Gestione utenti)
INSERT INTO utente_registrato (nome, cognome, matricola, email, password_hash, ruolo, stato) VALUES
    ('Antonio',  'Russo',    NULL,         'a.russo@unisa.it',                '$2a$10$kjj.yaDxdvBJ0ypPrGV7OOhRLJu9aoluYRFy8MPesO7XiuvdshTy2', 'AMMINISTRATORE', 'Attivo'),
    ('Giuseppe', 'Esposito', NULL,         'g.esposito@unisa.it',             '$2a$10$kjj.yaDxdvBJ0ypPrGV7OOhRLJu9aoluYRFy8MPesO7XiuvdshTy2', 'GESTORE',        'Attivo'),
    ('Mario',    'Rossi',    '0512105432', 'm.rossi@studenti.unisa.it',       '$2a$10$kjj.yaDxdvBJ0ypPrGV7OOhRLJu9aoluYRFy8MPesO7XiuvdshTy2', 'STUDENTE',       'Attivo'),
    ('Sara',     'Bianchi',  '0512106002', 's.bianchi@studenti.unisa.it',     '$2a$10$kjj.yaDxdvBJ0ypPrGV7OOhRLJu9aoluYRFy8MPesO7XiuvdshTy2', 'STUDENTE',       'Attivo'),
    ('Luca',     'De Rosa',  '0512103890', 'l.derosa@studenti.unisa.it',      '$2a$10$kjj.yaDxdvBJ0ypPrGV7OOhRLJu9aoluYRFy8MPesO7XiuvdshTy2', 'STUDENTE',       'Bloccato'),
    ('Elena',    'Marino',   '0512104417', 'e.marino12@studenti.unisa.it',    '$2a$10$kjj.yaDxdvBJ0ypPrGV7OOhRLJu9aoluYRFy8MPesO7XiuvdshTy2', 'STUDENTE',       'Attivo'),
    ('Martina',  'Santoro',  '0512105126', 'm.santoro7@studenti.unisa.it',    '$2a$10$kjj.yaDxdvBJ0ypPrGV7OOhRLJu9aoluYRFy8MPesO7XiuvdshTy2', 'STUDENTE',       'Attivo'),
    ('Chiara',   'Vivaldi',  '0512102811', 'c.vivaldi1@studenti.unisa.it',    '$2a$10$kjj.yaDxdvBJ0ypPrGV7OOhRLJu9aoluYRFy8MPesO7XiuvdshTy2', 'STUDENTE',       'Disattivato');

-- Dati specifici degli studenti
INSERT INTO studente (id_utente, numero_no_show, fine_blocco)
SELECT id_utente,
       CASE matricola
           WHEN '0512103890' THEN 3      -- Luca De Rosa: bloccato
           WHEN '0512104417' THEN 1      -- Elena Marino
           WHEN '0512105126' THEN 2      -- Martina Santoro
           WHEN '0512105432' THEN 1      -- Mario Rossi
           ELSE 0
       END,
       CASE matricola
           WHEN '0512103890' THEN '2026-11-20 23:59:59'
           ELSE NULL
       END
FROM utente_registrato
WHERE ruolo = 'STUDENTE';

-- Chiusura programmata (SC_GA_3, TC_GA_3)
INSERT INTO chiusura (id_aula, data, motivo)
SELECT id_aula, '2026-11-18', 'Lavori di sanificazione'
FROM aula
WHERE nome = 'Aula Studio Umanistica';
