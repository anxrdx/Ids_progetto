# StudyDesk

Web app per la prenotazione delle postazioni nelle aule studio del Dipartimento di Informatica
dell'Università di Salerno. Progetto di Ingegneria del Software, A.A. 2026/27 (prof. Carmine Gravino).

**Team:** Andrea Zottoli (0512122412), Manuel Picarella (0512122421), Giulia Nazzecone (0512122517)

## Tecnologie

Java 21, Spring Boot (MVC, Security, Data JPA), Thymeleaf, MySQL 8, Maven, JUnit 5, Mockito, JaCoCo, GitHub Actions.

## Primo avvio

1. Aprire il progetto in IntelliJ scegliendo `pom.xml` ("Open as Project").
   Se Maven dà errore: Settings → Build Tools → Maven → Maven home path = **Bundled (Maven 3)**.
2. Creare il database in MySQL Workbench eseguendo, in quest'ordine,
   `src/main/resources/db/studydesk_init.sql` (tabelle e regole di sistema) e
   `src/main/resources/db/studydesk_data.sql` (aule, postazioni, utenti e chiusure di prova).
   Gli script si possono rieseguire: ricreano il database da zero.
3. Copiare `src/main/resources/application-dev.properties.example` in
   `application-dev.properties` (stessa cartella) e inserire utente e password del proprio MySQL.
   Questo file è escluso da Git e non va condiviso.
4. Avviare `StudydeskApplication`. L'applicazione è disponibile su http://localhost:8080.

Da terminale: `.\mvnw.cmd clean verify` compila ed esegue tutti i test;
il report di copertura è in `target/site/jacoco/index.html`.

## Account di prova

Gli utenti di `studydesk_data.sql` hanno tutti la password `Password123!`:

| Utente | E-mail | Ruolo | Stato |
|---|---|---|---|
| Antonio Russo | a.russo@unisa.it | Amministratore | Attivo |
| Giuseppe Esposito | g.esposito@unisa.it | Gestore | Attivo |
|