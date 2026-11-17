# Laboratory 10 — The security subsystem

**Tolegen Alikhan · 2406-IS · Variant 2 · RWPSF 3305**

Topic: Spring Security, database users, BCrypt, roles and CSRF. Individual assignment: self-registration. Repository branch: https://github.com/tolegggn/spring-lab-01/tree/lab10. The same branch contains the Laboratory 11 continuation.

## Aim and continuity

Secure the existing PostgreSQL book catalogue so users must authenticate, only administrators can modify books or enter administration, and session-authenticated state changes require a CSRF token. The catalogue is continued from lab08. The standalone lab9 transaction application, migration files, tests and report are retained under lab9/ and use their own H2 database. The root catalogue now has a new Flyway migration history; it does not reuse H2's schema history.

The root uses Java 25, Spring Boot 4.1.1, Spring Security 7.1.1, PostgreSQL 16 and the compatible Thymeleaf security dialect (artifact thymeleaf-extras-springsecurity6, version 3.1.7.RELEASE). These preserve the catalogue's existing Boot version. Hibernate validates the schema. Flyway V1–V4 establish the catalogue, V5 creates users/roles, and V6 extends the already-applied genre constraint to the complete existing enum. No applied migration was changed to force validation to pass. This was verified on a fresh disposable PostgreSQL database, not by automatically adopting an existing Hibernate-owned schema.

## Local Windows demonstration

The screenshots in this report are original captures from the student's running Windows installation. The database container is springlab-lab10-db-15432, published at 127.0.0.1:15432; the application is available at localhost:8080. Port 15432 avoids a Windows binding restriction encountered on host port 5432. PostgreSQL still listens on port 5432 inside its container.

| Component | Evidence from the submitted Windows startup log |
| --- | --- |
| Compiler/runtime | Eclipse Temurin 25.0.5; javac 25.0.5 |
| Maven package | BUILD SUCCESS |
| PostgreSQL | Version 16.16; jdbc:postgresql://127.0.0.1:15432/springlab |
| Flyway | Six migrations applied; schema reached v6 |
| Application | Started SpringLab01Application; Tomcat on port 8080 |
| Tests during the startup command | Skipped by the launcher's package command; automated test evidence is reported separately below |

The original Windows startup log is retained as windows-startup.txt. Earlier automated verification was performed in the prepared Linux environment. Browser screenshots document the subsequent Windows demonstration; they are not presented as a Windows automated test run.

## Task 1 — Observe defaults, then configure the filter chain

The security starter was first tested in the prepared Linux environment before custom security configuration was introduced. Observations from that initial stage were captured in default-security.txt:

| Check | Observed result |
| --- | --- |
| Open /books with browser Accept: text/html | 302 redirect to /login |
| Default username/password | Username user; temporary password generated in application log |
| curl-style GET /api/books without an HTML Accept header | 401; default content negotiation selects an HTTP challenge |
| Generated password log line | Present before custom configuration |
| GET /login | 200; generated login form |

The temporary generated password was not copied into the report. The final application replaces the generated account with DatabaseUserDetailsService and BCryptPasswordEncoder; no in-memory manager or {noop} account remains.

The final chain has public home/login/registration/static/workshop routes, authenticated reader routes, administrator write/admin routes and denyAll last. GET /books/new is explicitly administrator-only before the broader GET /books rule. API writes remain session-authenticated and CSRF-protected. Anonymous protected requests redirect to the custom login page; authenticated insufficient-role requests receive 403. An unknown URL is denied rather than accidentally exposed. Login and POST logout were exercised using real sessions.

![Windows browser: the unauthenticated login page at localhost:8080/login](screenshots/windows/01-login.jpeg)

## Task 2 — Database users and BCrypt

AppUser maps app_user; its element collection maps user_role. AppUserRepository.findByUsername fetches roles. DatabaseUserDetailsService normalizes the username, loads the stored hash, prefixes each role with ROLE_ and maps enabled=false to a disabled principal. The PasswordEncoder bean is BCryptPasswordEncoder with cost 10. The seed migration contains only real generated BCrypt hashes of the synthetic teaching passwords, not plaintext values or placeholder hashes.

The Windows screenshot below shows actual psql query output, launched from PowerShell through docker exec. It displays both app_user and user_role. The command selects the account identifiers and stored password hashes, followed by the role assignments. The earlier cloud query captures are retained separately in database.txt and database.html.

![Windows PowerShell: PostgreSQL app_user BCrypt hashes and user_role assignments](screenshots/windows/06-postgresql-users-roles.jpeg)

| ID | Username in the Windows database | Roles |
| --- | --- | --- |
| 1 | user | USER |
| 2 | admin | USER, ADMIN |
| 3 | student_screenshot | USER |

The stored values visibly begin with $2a$10$. The newly registered account is present in both the database and the administrator page, with USER as its only role.

| Question | Answer and verification |
| --- | --- |
| What is stored in password_hash? | 60-character BCrypt hashes; SELECT output captured from PostgreSQL |
| Are two hashes of the same password identical? | No; GenerateLabHashes generated user123 twice and the outputs differ |
| How long is a BCrypt hash? | 60 characters; the database column allows 100 |
| What does $2a$10$ mean? | BCrypt revision 2a, cost 10 (work factor based on 2^10); the string contains the salt and result |
| What if enabled becomes false? | Authentication fails and returns /login?error; verified by disabledAccountCannotLogin |

Actual generated salt experiment: bcrypt-experiment.txt. Tests verify that both different hashes match the same original password. Wrong usernames, wrong passwords and disabled accounts expose the same login failure message. Administrator pages intentionally exclude password hashes; the database evidence is inspected separately.

## Task 3 — URL and method authorization

All create/update/delete/archive service entry points carry @PreAuthorize("hasRole('ADMIN')"). A service-level test invokes delete directly as USER and receives AccessDeniedException; the administrator call succeeds. This protects a future controller or another bean calling the same service even if its URL rule were mistakenly omitted.

The navigation displays the current username and authorities. Administration links, create forms and delete controls use sec:authorize. Server-side URL/method rules enforce the same restrictions; hidden links are only a usability feature.

The full matrix below was measured by security_smoke.py during the cloud HTTP run, using separate cookie jars and valid CSRF tokens for POST requests. The Windows screenshots separately demonstrate the reader's denied administrator request and the administrator's permitted request:

| Request | Anonymous | user | admin |
| --- | --- | --- | --- |
| GET / | 200 | 200 | 200 |
| GET /books | 302 login | 200 | 200 |
| POST /books, valid CSRF | 302 login | 403 | 302 redirect after create |
| GET /admin | 302 login | 403 | 200 |
| GET /nowhere | 302 login | 403 | 403 |

![Windows browser: user with ROLE_USER receives 403 when requesting /admin](screenshots/windows/02-user-admin-forbidden.jpeg)
![Windows browser: admin can open /admin and inspect users, roles and enabled status](screenshots/windows/05-admin-users.jpeg)

ExceptionTranslationFilter distinguishes unauthenticated access (AuthenticationEntryPoint starts login) from authenticated access denied by policy (AccessDeniedHandler returns 403). The denial page accepts forwards retaining the original method, so forbidden POST requests retain 403 instead of becoming 405. This was discovered by the real HTTP check and corrected before the final verification.

## Task 4 — CSRF experiment

Thymeleaf automatically inserts the hidden _csrf input in forms using th:action. The automated checks verified it in login, registration, create-book, delete-book and logout forms. The cloud HTTP log records only the first eight token characters and no session cookie. The Windows DevTools screenshot below shows the temporary local teaching form token; its first eight characters are 7Y1C61Jf.

For the Windows manual experiment, the administrator filled a book form with title CSRF Demo 17, author Test Author, year 2020 and genre NOVEL. DevTools selected the input using form[action="/books"] input[name="_csrf"]. Removing that input and submitting the form displayed 403 while the account remained admin. Opening a fresh form restored the hidden token; submitting the same valid data normally produced the success message Book «CSRF Demo 17» has been added.

![Windows DevTools: hidden _csrf input inside the POST /books form](screenshots/windows/07-csrf-hidden-field.jpeg)
![Windows browser: the administrator's book submission is rejected after the CSRF field is removed](screenshots/windows/08-csrf-forbidden.jpeg)
![Windows browser: the normal token-bearing submission adds CSRF Demo 17 successfully](screenshots/windows/09-book-created.jpeg)

The handout's first curl example omits the login CSRF token. With CSRF enabled that request is rejected too. The correct flow is GET /login to obtain a cookie and token, then POST /login with both, then read the authenticated form's fresh token before submitting a state change.

| Actual request | Result |
| --- | --- |
| POST /login with correct synthetic credentials, no CSRF token | 403 |
| GET /login, then POST /login with session and token | 302 to /books, authenticated |
| Authenticated POST /books with session, no CSRF token | 403; no new book |
| Same valid book data with session and CSRF token | 302 to /books; inserted book verified through the API |
| POST /logout without token | 403; session not logged out |
| POST /logout with token | 302 to login?logout; subsequent /books redirects to login |

CSRF uses a server-side session token and a masked request representation. Missing/invalid tokens cause CsrfFilter to invoke the AccessDeniedHandler with MissingCsrfTokenException or InvalidCsrfTokenException. Unsafe methods such as POST, PUT, PATCH and DELETE are checked; GET, HEAD, OPTIONS and TRACE are excluded by the default matcher and must not mutate application data. A hostile page cannot read the form token because the browser's same-origin policy prevents reading another origin's response; permissive CORS or XSS could undermine this protection.

## Variant 2 — Self-registration

GET /register displays a form; POST /register validates username, password and confirmation, hashes the password, then saves a USER account in a transaction. Username normalization makes names case-insensitive. A database unique constraint handles duplicates, including concurrent inserts. Password fields are never echoed into returned HTML, and passwords exceeding BCrypt's 72-byte UTF-8 limit are rejected. The server ignores a supplied roles=ADMIN parameter; roles are assigned by the service, not bound from the form.

Evidence: the real HTTP script registers a unique reader, signs in with it, checks /books=200 and /admin=403, and rejects the same username a second time. Integration tests verify that the stored value differs from the submitted password and BCrypt matches it. Mismatched passwords and submissions without CSRF are rejected.

The Windows demonstration independently created student_screenshot. A subsequent login opens the catalogue with ROLE_USER; the PostgreSQL query and administrator list confirm that account and its USER role. Reusing the name displays This username is already registered, and both password inputs are empty in the error response.

![Windows browser: the newly registered student_screenshot account signs in with ROLE_USER](screenshots/windows/03-registered-reader.jpeg)
![Windows browser: duplicate student_screenshot registration is rejected without echoing passwords](screenshots/windows/04-registration-duplicate.jpeg)

## Verification and reproduction

The recorded Linux automated run passed 37 root Java tests, including 12 security tests, 13 catalogue controller tests, nine form tests, two persistence tests and one application context test. The standalone lab9 suite passed 10 tests. The Lab 11 synthetic suite passed 20 tests. No tests were skipped in these verified suites. See test-results.txt, http-results.json and browser-results.txt for that evidence. The Windows launcher intentionally skips tests during packaging; its successful launch and manual demonstrations are evidenced by windows-startup.txt and the nine Windows screenshots in this report.

Use README.md to start PostgreSQL and the application. `sh mvnw verify` runs the root suite. With the application running, `python3 scripts/security_smoke.py` verifies real HTTP behavior. The Linux restart check reused PostgreSQL, reported no migration necessary and retained migration/book/user counts. The subsequent Windows run used START_SERVER.bat, selected the installed JDK 25.0.5 and connected to the separate port-15432 PostgreSQL container. To repeat tests in a new Windows PowerShell window, select JDK 25 and set SPRING_DATASOURCE_URL to jdbc:postgresql://127.0.0.1:15432/springlab first. The supplied screenshot originals have not been re-encoded or reconstructed.

## Defence answers

1. Security filters run before DispatcherServlet; they can authenticate or reject a request before any controller is invoked.
2. The starter secures endpoints by default and creates a temporary generated user/password unless application beans replace that configuration.
3. GET /books/42 matches the GET books reader rule; GET /books/new is caught first by its administrator-only rule.
4. denyAll closes any unlisted endpoint and follows specific matchers because the first matching rule wins.
5. hasRole("ADMIN") checks ROLE_ADMIN; hasAuthority("ADMIN") checks the exact ADMIN string. This project uses hasRole and ROLE_ authorities.
6. UserDetailsService answers who the account is and what hash/authorities/status it has; PasswordEncoder verifies the presented password against its hash.
7. The database stores BCrypt hashes, not reversible passwords. Roles live in user_role.
8. BCrypt generates a fresh per-password salt, so identical inputs produce different hashes while both still verify.
9. Cost 10 controls BCrypt's work factor. Production cost must be benchmarked against acceptable authentication latency and capacity.
10. Plain SHA-256 is fast and lacks the adaptive password work factor; it facilitates offline guessing compared with a password hashing function.
11. Uniform failures reduce username/account-status enumeration.
12. ExceptionTranslationFilter starts authentication for anonymous requests; insufficient authority after authentication becomes 403 through AccessDeniedHandler.
13. @PreAuthorize protects the business operation even when another controller or bean invokes it.
14. sec:authorize changes presentation only; a client can still forge an HTTP request, which server policy must reject.
15. Thymeleaf and Spring Security's request-data processing insert _csrf; the corresponding CSRF secret is maintained server-side in the session.
16. A missing/invalid request token triggers CsrfFilter's access-denied path and 403, independently of the session cookie being present.
17. Same-origin policy prevents another site reading the token from this origin. A token is not intended to protect against same-origin XSS.
18. State-changing methods are CSRF-checked; safe methods are excluded and must remain free of state changes.
19. Disabling CSRF may be appropriate for a carefully separated API that authenticates only with explicitly supplied non-cookie bearer credentials and does not use ambient browser authentication. Merely returning JSON does not establish that condition. CSRF remains enabled here.
20. Real database credentials, bearer tokens, session cookies and private signing keys must not enter Git. The committed passwords are explicitly public, synthetic local-lab fixtures.
21. This work addresses OWASP Top 10:2025 Broken Access Control, Authentication Failures, and Cryptographic Failures. It does not by itself establish protection against Injection; input validation and safe database access still require independent review.

## Conclusions

Authentication, authorization and CSRF protection answered different questions and required distinct negative tests. Database users and BCrypt replaced temporary credentials without exposing plaintext storage. URL and method rules protected the same operations while Thymeleaf hid unavailable controls. The real servlet/browser checks found a POST error-forward issue that controller-only assertions did not expose, demonstrating why both levels were necessary.

## References

Supplied Laboratory 10 handout; Spring Security reference (architecture, authorization, password storage and CSRF); OWASP Top 10:2025.

<!-- GENERATED APPENDIX -->

## Source listings

### SecurityConfiguration.java

```
package kz.iitu.springlab.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(10); }

    @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
                .requestMatchers("/", "/login", "/register", "/access-denied", "/css/**", "/lab11", "/lab11/**").permitAll()
                .requestMatchers("/books/new").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/books", "/books/**", "/api/books", "/api/books/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/books", "/books/**", "/api/books", "/api/books/**").hasRole("ADMIN")
                .requestMatchers("/admin", "/admin/**", "/swagger-ui/**", "/v3/api-docs/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/hello", "/api/info", "/api/stats", "/api/lab2/**", "/lifecycle", "/scope").hasAnyRole("USER", "ADMIN")
                .anyRequest().denyAll())
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/books", true).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .exceptionHandling(errors -> errors.accessDeniedPage("/access-denied"));
        // CSRF stays enabled, including login, registration, API writes and logout.
        return http.build();
    }
}
```

### DatabaseUserDetailsService.java

```
package kz.iitu.springlab.security;

import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final AppUserRepository users;
    public DatabaseUserDetailsService(AppUserRepository users) { this.users = users; }

    @Override @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        AppUser u = users.findByUsername(username.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        return User.withUsername(u.getUsername()).password(u.getPasswordHash())
                .authorities(u.getRoles().stream().map(r -> "ROLE_" + r).toArray(String[]::new))
                .disabled(!u.isEnabled()).build();
    }
}
```

### V5__security.sql

```
-- Local teaching accounts only. BCrypt cost 10; no plaintext password is stored.
CREATE TABLE app_user (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE user_role (
    user_id BIGINT NOT NULL REFERENCES app_user(id),
    role VARCHAR(20) NOT NULL,
    PRIMARY KEY (user_id, role),
    CONSTRAINT user_role_valid CHECK (role IN ('USER', 'ADMIN'))
);
INSERT INTO app_user (username, password_hash) VALUES
('user', '$2a$10$bpeYxSjZ4gQZdCute0mAfOAOhdyJqYdzTdWBy.RMDZNZh0IZgBHaq'),
('admin', '$2a$10$qx7RcSbVId5tiNiZrtCshOK1ux3/2XoC013EPq3ZLKN/fCN3VV61G');
INSERT INTO user_role (user_id, role) SELECT id, 'USER' FROM app_user;
INSERT INTO user_role (user_id, role) SELECT id, 'ADMIN' FROM app_user WHERE username='admin';
```

### RegistrationService.java

```
package kz.iitu.springlab.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    public RegistrationService(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users; this.encoder = encoder;
    }
    @Transactional
    public void register(String username, String password) {
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("BCrypt passwords must fit in 72 UTF-8 bytes");
        }
        users.saveAndFlush(new AppUser(username, encoder.encode(password)));
    }
}
```

### Captured evidence: default-security.txt

```
/books: status=401, Location=-
/api/books: status=401, Location=-
/login: status=200, Location=-
Default username: user; password generated in application log.
Generated password log line present: True
/books with browser Accept=text/html: status=302, Location=http://127.0.0.1:8080/login
```

### Captured evidence: bcrypt-experiment.txt

```
user=$2a$10$bpeYxSjZ4gQZdCute0mAfOAOhdyJqYdzTdWBy.RMDZNZh0IZgBHaq
admin=$2a$10$qx7RcSbVId5tiNiZrtCshOK1ux3/2XoC013EPq3ZLKN/fCN3VV61G
user_again=$2a$10$A3zjZMevRJQ3PJRuwc76su1gMB2AYBqjaST/lkJ6e/xSbf9klOYce
```

### Captured evidence: http-results.json

```
{
  "access_matrix": [
    {
      "request": "GET /",
      "anonymous": 200,
      "user": 200,
      "admin": 200
    },
    {
      "request": "GET /books",
      "anonymous": 302,
      "user": 200,
      "admin": 200
    },
    {
      "request": "GET /admin",
      "anonymous": 302,
      "user": 403,
      "admin": 200
    },
    {
      "request": "GET /nowhere",
      "anonymous": 302,
      "user": 403,
      "admin": 403
    },
    {
      "request": "POST /books (valid CSRF)",
      "anonymous": 302,
      "user": 403,
      "admin": 302
    }
  ],
  "csrf": {
    "login_without_token": 403,
    "authenticated_post_without_token": 403,
    "authenticated_post_with_token": 302,
    "field": "_csrf",
    "token_prefix": "7bQE26fC"
  },
  "registration": {
    "username": "reader_0daeadbc",
    "duplicate_rejected": true,
    "cannot_self_assign_admin": true
  },
  "logout": {
    "without_csrf": 403,
    "with_csrf": 302
  },
  "result": "PASS"
}
```

### Captured evidence: test-results.txt

```
kz.iitu.springlab.BookControllerTest: tests=13, failures=0, errors=0, skipped=0
kz.iitu.springlab.BookFormValidationTest: tests=9, failures=0, errors=0, skipped=0
kz.iitu.springlab.Lab8PersistenceTest: tests=2, failures=0, errors=0, skipped=0
kz.iitu.springlab.SecurityIntegrationTest: tests=12, failures=0, errors=0, skipped=0
kz.iitu.springlab.SpringLab01ApplicationTests: tests=1, failures=0, errors=0, skipped=0
Standalone lab9: 10 tests, failures=0, errors=0, skipped=0.
Lab11 Python: 20 tests, OK.
```

### Captured evidence: browser-results.txt

```
PASS: Chromium login, role-aware controls, real 403, registration errors, CSRF field and RBAC/ABAC interactions.
```

### Captured evidence: restart-results.txt

```
PASS: Linux start-local.sh; PostgreSQL reused; root application restarted; no migration necessary; persisted counts unchanged (migrations|books|users): 6|8|4; home/login/workshop HTTP 200.
```
