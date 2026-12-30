-- TC_GP_1, pre-condizione: "mentre Mario visualizza la piantina dell'Aula Studio Falcone e Borsellino,
-- la studentessa Sara prenota la Postazione 09 per il 18/11/2026 dalle 09:00 alle 12:00".
-- Da eseguire in MySQL Workbench DOPO che Mario ha selezionato la Postazione 09 e PRIMA di
-- "Conferma prenotazione". In alternativa Sara può prenotare dall'interfaccia in un secondo browser.
-- Proprietario: Manuel Picarella.

USE studydesk;

INSERT INTO prenotazione (id_studente, id_postazione, data, ora_inizio, ora_fine, stato, scadenza_check_in)
SELECT u.id_utente, p.id_postazione, '2026-11-18', '09:00', '12:00', 'In attesa di check-in', '2026-11-18 09:15:00'
FROM utente_registrato u, postazione p JOIN aula a ON a.id_aula = p.id_aula
WHERE u.email = 's.bianchi@studenti.unisa.it'
  AND a.nome = 'Aula Studio Falcone e Borsellino'
  AND p.numero = 9;
