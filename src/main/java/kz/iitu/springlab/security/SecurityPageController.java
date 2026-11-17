package kz.iitu.springlab.security;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@Controller
public class SecurityPageController {
    private final RegistrationService registration;
    private final AppUserRepository users;
    public SecurityPageController(RegistrationService registration, AppUserRepository users) {
        this.registration = registration; this.users = users;
    }
    @GetMapping("/") public String home() { return "home"; }
    @GetMapping("/login") public String login() { return "security/login"; }
    @GetMapping("/register") public String register(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return "security/register";
    }
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult errors) {
        if (!java.util.Objects.equals(form.getPassword(), form.getConfirmPassword())) {
            errors.rejectValue("confirmPassword", "mismatch", "Passwords do not match");
        }
        if (!errors.hasErrors()) {
            try {
                registration.register(form.getUsername(), form.getPassword());
                return "redirect:/login?registered";
            } catch (DataIntegrityViolationException e) {
                errors.rejectValue("username", "duplicate", "This username is already registered");
            } catch (IllegalArgumentException e) {
                errors.rejectValue("password", "length", e.getMessage());
            }
        }
        // Password inputs use no th:field: submitted passwords are never echoed into HTML.
        return "security/register";
    }
    @GetMapping("/admin") @PreAuthorize("hasRole('ADMIN')") @Transactional(readOnly = true)
    public String admin(Model model) {
        model.addAttribute("users", users.findAll().stream()
                .map(u -> new UserRow(u.getUsername(), u.getRoles().toString(), u.isEnabled())).toList());
        return "security/admin";
    }
    // AccessDeniedHandler forwards with the original HTTP method, including POST/DELETE.
    @RequestMapping("/access-denied") @ResponseStatus(HttpStatus.FORBIDDEN)
    public String denied() { return "security/denied"; }
    public record UserRow(String username, String roles, boolean enabled) { }
}
