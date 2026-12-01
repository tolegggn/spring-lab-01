# Laboratory Work 12 · Testing Spring Applications

A Spring Boot 3.5 task-management API. The assigned example, `1+1=2`, is used as a task title. The HTTP test creates two records with that title and reads each by its generated ID.

[First-person lab report (PDF)](report/Laboratory_Work_12_Report_EN.pdf) · [Word version](report/Laboratory_Work_12_Report_EN.docx) · [Screenshots](report/screenshots)

## Run the application

Use Java 17 or later and Maven 3.8 or later. From this directory, run:

```sh
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=3000
```

The application uses an in-memory H2 database by default. From the repository root, you can use the pinned wrapper instead of an installed Maven, for example `bash ./mvnw -f testing-spring-lab/pom.xml clean test`.

| Method | Path | Request body | Success |
| --- | --- | --- | --- |
| POST | `/api/tasks` | `{"title":"1+1=2"}` | 201 and a `Location` header |
| GET | `/api/tasks` | | 200 and a JSON array |
| GET | `/api/tasks/{id}` | | 200 and the requested task |
| PATCH | `/api/tasks/{id}` | `{"completed":true}` | 200 and the updated task |
| DELETE | `/api/tasks/{id}` | | 204 |

Each task has an ID, title, completion flag, and creation timestamp. Missing tasks return 404. Invalid request bodies return 400.

## Run the tests

Run these commands from `testing-spring-lab`.

| Command | What it runs |
| --- | --- |
| `mvn -Dtest=TaskServiceTest test` | JUnit 5 service unit tests using Mockito |
| `mvn -Dtest=TaskControllerTest,TaskRepositoryTest test` | MVC and H2 persistence slices |
| `mvn -Dtest=TaskHttpTest test` | Real HTTP against embedded Tomcat with H2 |
| `mvn clean test jacoco:report` | All of the above and their coverage, without Docker |
| `mvn clean -Dit.test=TaskPostgresIT verify` | Full suite, including the Docker-backed PostgreSQL test |

For the full suite, start Docker and make sure the Docker socket is accessible to Maven. Testcontainers starts PostgreSQL 16 and Spring Boot obtains its connection details from `@ServiceConnection`. Spring Boot 3.5 uses Spring Framework 6.2, so the HTTP test uses `TestRestTemplate` with a random server port. MockMvc exercises Spring MVC without a server.

Open `target/site/jacoco/index.html` after running the suite. The baseline and final screenshots in the report were captured from separate clean runs.
