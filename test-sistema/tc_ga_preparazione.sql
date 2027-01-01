-- Test di sistema di UC_GA_1 (TC_GA_1 – TC_GA_6): stato iniziale comune.
-- Da eseguire in MySQL Workbench PRIMA di lanciare la suite StudyDesk_TC_GA.side
-- (dopo studydesk_init.sql e studydesk_data.sql). Riporta chiusure e prenotazioni alle pre-condizioni del TCS:
--   - una sola chiusura: Aula Studio Umanistica, 18/11/2026, "Lavori di sanificazione" (TC_GA_3);
--   - Aula Studio Informatica senza chiusure e senza prenotazioni il 27/11/2026 (TC_GA_1, TC_GA_4);
--   - Aula Studio Falcone e Borsellino: 18 prenotazioni attive il 20/11/2026 e 1 il 21/11/2026 (TC_GA_5);
--   - Biblioteca Scientifica – Sala Studio A: 9 prenotazioni attive il 25/11/2026 (TC_GA_6).
-- Le prenotazioni sono dei 6 studenti di prova, in fasce che per ogni studente non si sovrappongono.
-- Caso d'uso di Giulia Nazzecone (Gestione Aule).

USE studydesk;

SET SQL_SAFE_UPDATES = 0;

DELETE FROM prenotazione;
DELETE FROM chiusura;

INSERT INTO chiusura (id_aula, data, motivo)
SELECT id_aula, '2026-11-18', 'Lavori di sanificazione' FROM aula WHERE nome = 'Aula Studio Umanistica';

-- Studenti numerati da 0 a 5 (Mario è lo 0) e fasce orarie numerate da 0 a 2
DROP TEMPORARY TABLE IF EXISTS tmp_studenti;
CREATE TEMPORARY TABLE tmp_studenti AS
SELECT s.id_utente, ROW_NUMBER() OVER (ORDER BY (u.email = 'm.rossi@studenti.unisa.it') DESC, u.email) - 1 AS k
FROM studente s JOIN utente_registrato u ON u.id_utente = s.id_utente;

DROP TEMPORARY TABLE IF EXISTS tmp_fasce;
CREATE TEMPORARY TABLE tmp_fasce (f INT, inizio TIME, fine TIME);
INSERT INTO tmp_fasce VALUES (0, '09:00:00', '11:00:00'), (1, '11:00:00', '13:00:00'), (2, '14:00:00', '16:00:00');

-- Falcone e Borsellino, 20/11/2026: postazioni 1–18; la postazione n è dello studente (n-1) % 6 nella fascia (n-1) / 6
INSERT INTO prenotazione (id_studente, id_postazione, data, ora_inizio, ora_fine, stato, scadenza_check_in)
SELECT st.id_utente, p.id_postazione, '2026-11-20', f.inizio, f.fine, 'In attesa di check-in',
       TIMESTAMP('2026-11-20', f.inizio) + INTERVAL 15 MINUTE
FROM postazione p
JOIN aula a ON a.id_aula = p.id_aula AND a.nome = 'Aula Studio Falcone e Borsellino'
JOIN tmp_studenti st ON st.k = (p.numero - 1) % 6
JOIN tmp_fasce f ON f.f = FLOOR((p.numero - 1) / 6)
WHERE p.numero BETWEEN 1 AND 18;

-- Falcone e Borsellino, 21/11/2026: una prenotazione di Mario, che deve restare invariata (TC_GA_5)
INSERT INTO prenotazione (id_studente, id_postazione, data, ora_inizio, ora_fine, stato, scadenza_check_in)
SELECT st.id_utente, p.id_postazione, '2026-11-21', '09:00:00', '11:00:00', 'In attesa di check-in',
       TIMESTAMP('2026-11-21', '09:00:00') + INTERVAL 15 MINUTE
FROM postazione p
JOIN aula a ON a.id_aula = p.id_aula AND a.nome = 'Aula Studio Falcone e Borsellino'
JOIN tmp_studenti st ON st.k = 0
WHERE p.numero = 1;

-- Biblioteca Scientifica – Sala Studio A, 25/11/2026: postazioni 1–9 (TC_GA_6)
INSERT INTO prenotazione (id_studente, id_postazione, data, ora_inizio, ora_fine, stato, scadenza_check_in)
SELECT st.id_utente, p.id_postazione, '2026-11-25', f.inizio, f.fine, 'In attesa di check-in',
       TIMESTAMP('2026-11-25', f.inizio) + INTERVAL 15 MINUTE
FROM postazione p
JOIN aula a ON a.id_aula = p.id_aula AND a.nome LIKE 'Biblioteca Scientifica%'
JOIN tmp_studenti st ON st.k = (p.numero - 1) % 6
JOIN tmp_fasce f ON f.f = FLOOR((p.numero - 1) / 6)
WHERE p.numero BETWEEN 1 AND 9;

DROP TEMPORARY TABLE tmp_studenti;
DROP TEMPORARY TABLE tmp_fasce;

-- Regole di sistema con i valori predefiniti (Test Plan)
UPDATE regole_sistema
SET durata_massima = 4, tempo_check_in = 15, numero_no_show_blocco = 3, durata_blocco = 7
WHERE id_regole = 1;

SET SQL_SAFE_UPDATES = 1;

-- Controllo: devono uscire 18, 1 e 9
SELECT data, COUNT(*) AS prenotazioni FROM prenotazione GROUP BY data ORDER BY data;
