# Spring Lab — Laboratories 10 and 11

Tolegen Alikhan · 2406-IS · variant 2.

This continuation uses the book catalogue from `lab08`, retains laboratory 9 unchanged in `lab9/`, and adds database authentication and the token-security workshop. Laboratories 10 and 11 are maintained together on branch [`lab10`](https://github.com/tolegggn/spring-lab-01/tree/lab10). The startup helpers prepare and run the application locally; they do not publish Git changes or cloud environments.

## Start on your computer

Install **JDK 25** and **Docker Desktop** (running). The checked-in wrapper supplies Maven 3.9.16.

- Windows: extract the project and run `START_SERVER.bat` from the extracted folder, beside `pom.xml`. The helper looks for JDK 25 in JAVA_HOME, PATH, IntelliJ's user `.jdks` folder and common installation directories. If none is found, it downloads portable Eclipse Temurin 25.0.5+8 for x64 Windows into the project's ignored `.tools` folder, checks the pinned official SHA-256 before extraction, and uses that JDK for both Maven and the application. This changes JAVA_HOME/PATH only in the helper process; it does not uninstall or change another Java installation. The download requires Internet access to GitHub and can take a few minutes. For viewing code in IntelliJ, select the same JDK as Project SDK.
- The Windows helper uses host port **15432**, container `springlab-lab10-db-15432`, and sets the application's datasource URL to the same port. This avoids a blocked or occupied host port 5432. Set `LAB_DB_PORT` to another available port if necessary; each port uses its own container and database.
- Linux/macOS: `bash scripts/start-local.sh` uses host port **5432** and container `springlab-lab10-db`.

Both helpers start or reuse their PostgreSQL 16 container, wait for readiness, build the application and run it. They retain the database; they do not remove containers or reset existing data. A container created by an earlier helper on port 5432 is preserved when the Windows helper creates the separate port-15432 database. No system-wide Maven installation is needed. The Windows helper is supplied for local use; the alternate-port database connection is validated in Linux, while the .bat file itself requires Windows.

After the startup log says `Started SpringLab01Application`, open the application's root page on **localhost, port 8080**. Pages: `/books`, `/login`, `/register`, `/admin`, `/lab11`.

Synthetic teaching accounts:

| Username | Password | Roles |
| --- | --- | --- |
| user | user123 | USER |
| admin | admin123 | USER, ADMIN |

New registrations have only USER. These publicly documented passwords are for the local laboratory only. The application uses PostgreSQL, BCrypt, sessions, CSRF and method authorization; `/lab11` uses synthetic data and does not configure a real OAuth provider.

## PostgreSQL and migration history

Defaults use `jdbc:postgresql://localhost:5432/springlab` with local teaching user/password `springlab`. Override with `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` when necessary. Do not use a production database for lab tests.

Flyway owns the root catalogue schema: V1 tables, V2 sample data, V3 indexes, V4 constraints, V5 users/roles, V6 completion of the genre constraint. Hibernate uses `validate`; restarting does not recreate tables or seed duplicate users. The root did not previously have Flyway migrations: this is a new catalogue migration history. The standalone H2 database and V1–V3 migrations of lab9 remain separate. An existing lab08 database created by Hibernate needs an explicit migration/adoption plan; do not enable automatic baseline or delete its data. The supplied helper creates a fresh local lab database.

## Tests

With the local PostgreSQL container running, from the repository root (use the corresponding datasource URL if your database is on port 15432):

```sh
sh mvnw -B -ntp verify
python3 scripts/security_smoke.py
python3 -m unittest discover -s lab11 -p 'test_*.py' -v
sh mvnw -B -ntp -f lab9/pom.xml verify
```

`security_smoke.py` requires the running root application. It uses synthetic accounts, checks all 15 access-matrix cells, creates a uniquely named reader, verifies registration/roles and creates then deletes its own test books. Every successful run intentionally leaves one demo reader in the local database. Existing Java controller tests now include the real Spring Security filter chain and use authenticated administrators and CSRF. Their writes roll back after each test.

In this Codex cloud instance, activate Java and the current proxy before Maven commands:

```sh
source /workspace/.setup/spring-lab-01/env.sh
sh mvnw -B -ntp -s /workspace/.setup/spring-lab-01/maven-settings.xml verify
```

That activation helper refreshes the instance's Maven proxy and CA settings. It is outside Git and is not required on ordinary local networks. Never disable TLS verification to solve a proxy problem.

On Windows, a separate PowerShell window does not inherit variables from the helper. To run tests against its port-15432 database, set the URL in that window first:

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:15432/springlab'
.\mvnw.cmd -B -ntp verify
```

To inspect the Windows helper's database:

```powershell
docker exec -it springlab-lab10-db-15432 psql -U springlab -d springlab
```

## Reports and evidence

- `docs/lab10/REPORT.md` and `Lab10_Report_Tolegen_Alikhan_2406-IS.docx`: tasks 1–4, variant 2, SQL, the access matrix and genuine Chromium screenshots.
- `docs/lab11/REPORT.md` and `Lab11_Report_Tolegen_Alikhan_2406-IS.docx`: tasks A–F, OAuth diagram, conclusion, policy checks and workshop screenshots.
- `docs/lab10/http-results.json`, `test-results.txt`, `browser-results.txt`, `database.txt`: captured verification.
- `lab9/`: the earlier transaction project, its report and its independently rechecked tests.

Optional evidence tooling: Python `playwright`, `python-docx`, Chromium and Graphviz. `python3 scripts/browser_evidence.py` captures fresh browser evidence against the running app. `python3 scripts/generate_reports.py` regenerates the two DOCX reports from Markdown and captured evidence. Runtime screenshots never fabricate browser chrome or test results.

The supplied assignment asks for a live defence. Saved reports and passing tests support that demonstration; they do not establish that a lecturer has assessed or accepted the work.
