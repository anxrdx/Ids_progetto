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
| Mario Rossi | m.rossi@studenti.unisa.it | Studente | Attivo |
| Sara Bianchi | s.bianchi@studenti.unisa.it | Studente | Attivo |
| Luca De Rosa | l.derosa@studenti.unisa.it | Studente | Bloccato fino al 20/11/2026 |
| Chiara Vivaldi | c.vivaldi1@studenti.unisa.it | Studente | Disattivato |

Sono gli utenti di scenari, test case e mock-up del RAD. Il login legge gli utenti dal database:
Chiara Vivaldi, con account "Disattivato", non riesce ad accedere (RF_GS_2).

## Struttura e proprietari

Il codice segue i sottosistemi dell'SDD. Ogni package ha un proprietario, che approva le modifiche al proprio codice.

| Package `it.unisa.studydesk.` | Sottosistema (SDD) | Facade (ODD) | Proprietario |
|---|---|---|---|
| `config` | Configurazione, filtro di accesso | – | Andrea |
| `model`, `dao` | Accesso ai Dati (UtenteDAO, StudenteDAO, AulaDAO, …) | – | Manuel |
| `prenotazioni` | Prenotazioni | PrenotazioneService | Manuel |
| `scadenze` | Scadenze e No-show | ScadenzeService | Manuel |
| `aule` | Gestione Aule e Chiusure | AulaService, ChiusuraService | Giulia |
| `autenticazione` | Autenticazione | AutenticazioneService, AutorizzazioneService | Andrea |
| `registrazione` | Registrazione | RegistrazioneService | Andrea |
| `utenti` | Gestione Utenti | UtenteService | Andrea |
| `regole` | Gestione Regole di Sistema | RegoleSistemaService | Andrea |

Le pagine Thymeleaf sono in `src/main/resources/templates/<sottosistema>/` e usano il layout comune
`templates/fragments/layout.html`. Il foglio di stile comune `static/css/studydesk.css` è di Giulia.

## Regole di lavoro

- Non si lavora su `main`: ogni attività ha un branch `feature/<argomento>` (es. `feature/chiusura-aula`).
- Pull request piccole, una per attività, con la CI verde.
- Revisioni: Andrea rivede le pull request di Manuel e Giulia; quelle di Andrea le approvano Manuel o Giulia.
- Un Controller usa soltanto la facade del proprio sottosistema; una facade usa un altro sottosistema
  soltanto tramite la sua facade (ODD, pattern Facade).
- I Service ricevono il `Clock` per iniezione e non usano `LocalDateTime.now()`, così i test fissano l'orario.
  Nei test si usa `TestClockConfig` (src/test/.../config), fisso al 16/11/2026 alle 09:00 come nel Test Plan.

## Test di sistema

Le suite di Selenium IDE sono nella cartella `test-sistema/`: `StudyDesk_TC_GP.side` (UC_GP_1),
`StudyDesk_TC_GA.side` (UC_GA_1) e `StudyDesk_UC_GS_1.side` (UC_GS_1), con gli script SQL che preparano i dati.
Per eseguirle si avvia l'applicazione con i profili `dev,sistema`: l'orologio è fisso al 16/11/2026 alle 09:00,
la data delle pre-condizioni del TCS. Prima di ogni suite si ricaricano `studydesk_init.sql` e `studydesk_data.sql`.