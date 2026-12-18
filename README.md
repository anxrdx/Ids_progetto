# StudyDesk

Web app per la prenotazione delle postazioni nelle aule studio del Dipartimento di Informatica
dell'Università di Salerno. Progetto di Ingegneria del Software, A.A. 2026/27 (prof. Carmine Gravino).

**Team:** Andrea Zottoli (0512122412), Manuel Picarella (0512122421), Giulia Nazzecone (0512122517)

## Tecnologie

Java 21, Spring Boot (MVC, Security, Data JPA), Thymeleaf, MySQL 8, Maven, JUnit 5, Mockito, JaCoCo, GitHub Actions.

## Primo avvio

1. Aprire il progetto in IntelliJ scegliendo `pom.xml` ("Open as Project").
   Se Maven dà errore: Settings → Build Tools → Maven → Maven home path = **Bundled (Maven 3)**.
2. Creare il database eseguendo `src/main/resources/db/studydesk_init.sql` in MySQL Workbench.
3. Copiare `src/main/resources/application-dev.properties.example` in
   `application-dev.properties` (stessa cartella) e inserire utente e password del proprio MySQL.
   Questo file è escluso da Git e non va condiviso.
4. Avviare `StudydeskApplication`. L'applicazione è disponibile su http://localhost:8080.

Da terminale: `.\mvnw.cmd clean verify` compila ed esegue tutti i test;
il report di copertura è in `target/site/jacoco/index.html`.

## Struttura e proprietari

Il codice segue i sottosistemi dell'SDD. Ogni package ha un proprietario, che approva le modifiche al proprio codice.

| Package `it.unisa.studydesk.` | Sottosistema (SDD) | Facade (ODD) | Proprietario |
|---|---|---|---|
| `config` | Configurazione, filtro di accesso | – | Andrea |
| `model`, `dao` | Accesso ai Dati | – | Manuel |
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
- Review a rotazione: Manuel rivede Giulia, Giulia rivede Andrea, Andrea rivede Manuel.
- Un Controller usa soltanto la facade del proprio sottosistema; una facade usa un altro sottosistema
  soltanto tramite la sua facade (ODD, pattern Facade).
- I Service ricevono il `Clock` per iniezione e non usano `LocalDateTime.now()`, così i test fissano l'orario.
