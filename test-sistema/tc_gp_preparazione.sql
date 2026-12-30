-- Test di sistema di UC_GP_1 (TC_GP_1, TC_GP_2, TC_GP_3): stato iniziale comune.
-- Da eseguire in MySQL Workbench PRIMA di ogni test case (Test Plan: dataset noto prima di ogni esecuzione).
-- Cancella tutte le prenotazioni e riporta Mario e Sara allo stato "Attivo" con 0 no-show.
-- Proprietario: Manuel Picarella.

USE studydesk;

SET SQL_SAFE_UPDATES = 0;

DELETE FROM prenotazione;

UPDATE utente_registrato SET stato = 'Attivo'
WHERE email IN ('m.rossi@studenti.unisa.it', 's.bianchi@studenti.unisa.it');

UPDATE studente s
JOIN utente_registrato u ON u.id_utente = s.id_utente
SET s.numero_no_show = 0, s.fine_blocco = NULL
WHERE u.email IN ('m.rossi@studenti.unisa.it', 's.bianchi@studenti.unisa.it');

-- Regole di sistema con i valori predefiniti (Test Plan)
UPDATE regole_sistema
SET durata_massima = 4, tempo_check_in = 15, numero_no_show_blocco = 3, durata_blocco = 7
WHERE id_regole = 1;

SET SQL_SAFE_UPDATES = 1;
