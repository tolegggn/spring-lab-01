package kz.iitu.springlab;

import kz.iitu.springlab.catalog.BookService;
import kz.iitu.springlab.security.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class SecurityIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired BookService books;
    @Autowired JdbcTemplate jdbc;
    MockMvc mvc;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }
    @Test void anonymousRedirectAndDenyByDefault() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/books")).andExpect(status().isFound()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/api/books")).andExpect(status().isFound());
        mvc.perform(get("/admin")).andExpect(status().isFound());
        mvc.perform(get("/nowhere")).andExpect(status().isFound());
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("name=\"_csrf\"")));
    }
    @Test @WithMockUser(roles = "USER") void readerCannotWriteOrSeeAdmin() throws Exception {
        mvc.perform(get("/books")).andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Add a New Book"))))
            .andExpect(content().string(not(containsString(">Administration</a>"))));
        mvc.perform(get("/admin")).andExpect(status().isForbidden());
        mvc.perform(get("/books/new")).andExpect(status().isForbidden());
        mvc.perform(post("/books").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(delete("/api/books/1").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/nowhere")).andExpect(status().isForbidden());
        // The denial page must preserve 403 when a real servlet forwards a POST.
        mvc.perform(post("/access-denied").with(csrf())).andExpect(status().isForbidden());
    }
    @Test @WithMockUser(roles = "ADMIN") void adminCanReadUsersAndForm() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isOk())
            .andExpect(content().string(containsString("Registered users")))
            .andExpect(content().string(not(containsString("$2a$10$"))));
        mvc.perform(get("/books")).andExpect(status().isOk())
            .andExpect(content().string(containsString("Add a New Book")))
            .andExpect(content().string(containsString("name=\"_csrf\"")));
        mvc.perform(get("/books/new")).andExpect(status().isOk());
        mvc.perform(get("/nowhere")).andExpect(status().isForbidden());
    }
    @Test @WithMockUser(roles = "ADMIN") void csrfRequiredOnCreateAndLogout() throws Exception {
        long count = jdbc.queryForObject("select count(*) from book", Long.class);
        mvc.perform(post("/books").param("title", "Forged").param("author", "Test Author")
            .param("year", "2020").param("genre", "NOVEL")).andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select count(*) from book", Long.class)).isEqualTo(count);
        mvc.perform(post("/books").with(csrf()).param("title", "Genuine").param("author", "Test Author")
            .param("year", "2020").param("genre", "NOVEL")).andExpect(status().isFound()).andExpect(redirectedUrl("/books"));
        assertThat(jdbc.queryForObject("select count(*) from book", Long.class)).isEqualTo(count + 1);
        mvc.perform(post("/logout")).andExpect(status().isForbidden());
        mvc.perform(post("/logout").with(csrf())).andExpect(status().isFound());
    }
    @Test void databaseLoginAndGenericFailure() throws Exception {
        mvc.perform(post("/login").with(csrf()).param("username", "user").param("password", "user123"))
            .andExpect(authenticated().withUsername("user")).andExpect(redirectedUrl("/books"));
        mvc.perform(post("/login").with(csrf()).param("username", "admin").param("password", "admin123"))
            .andExpect(authenticated().withRoles("USER", "ADMIN"));
        mvc.perform(post("/login").with(csrf()).param("username", "user").param("password", "wrong"))
            .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/login").with(csrf()).param("username", "missing-user").param("password", "wrong"))
            .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
    }
    @Test void disabledAccountCannotLogin() throws Exception {
        jdbc.update("update app_user set enabled=false where username='user'");
        mvc.perform(post("/login").with(csrf()).param("username", "user").param("password", "user123"))
            .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
    }
    @Test void bcryptSaltAndSeedHashes() {
        String first = encoder.encode("synthetic-password"), second = encoder.encode("synthetic-password");
        assertThat(first).hasSize(60).isNotEqualTo(second);
        assertThat(encoder.matches("synthetic-password", first)).isTrue();
        assertThat(encoder.matches("synthetic-password", second)).isTrue();
        assertThat(encoder.matches("user123", users.findByUsername("user").orElseThrow().getPasswordHash())).isTrue();
        assertThat(encoder.matches("admin123", users.findByUsername("admin").orElseThrow().getPasswordHash())).isTrue();
    }
    @Test void registrationHashesPasswordAndCannotChooseAdminRole() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username", "NewReader")
            .param("password", "reader123").param("confirmPassword", "reader123").param("roles", "ADMIN"))
            .andExpect(redirectedUrl("/login?registered"));
        AppUser saved = users.findByUsername("newreader").orElseThrow();
        assertThat(saved.getRoles()).containsExactly("USER");
        assertThat(saved.getPasswordHash()).hasSize(60).isNotEqualTo("reader123");
        assertThat(encoder.matches("reader123", saved.getPasswordHash())).isTrue();
    }
    @Test void duplicateAndMismatchedRegistrationRejectedWithoutEchoingPassword() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username", "USER")
            .param("password", "duplicate123").param("confirmPassword", "duplicate123"))
            .andExpect(view().name("security/register"))
            .andExpect(model().attributeHasFieldErrors("form", "username"))
            .andExpect(content().string(not(containsString("duplicate123"))));
        // Duplicate INSERT marks this transaction rollback-only; use existing-row count only.
    }
    @Test void invalidRegistrationAndMissingCsrfRejected() throws Exception {
        mvc.perform(post("/register").param("username", "blocked")).andExpect(status().isForbidden());
        mvc.perform(post("/register").with(csrf()).param("username", "reader")
            .param("password", "reader123").param("confirmPassword", "different"))
            .andExpect(model().attributeHasFieldErrors("form", "confirmPassword"))
            .andExpect(content().string(not(containsString("reader123"))));
        assertThat(users.findByUsername("reader")).isEmpty();
    }
    @Test @WithMockUser(roles = "USER") void serviceProtectedWithoutController() {
        assertThatThrownBy(() -> books.delete(999999)).isInstanceOf(AccessDeniedException.class);
    }
    @Test @WithMockUser(roles = "ADMIN") void serviceAllowsAdmin() {
        assertThat(books.delete(999999)).isFalse();
    }
}
