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
