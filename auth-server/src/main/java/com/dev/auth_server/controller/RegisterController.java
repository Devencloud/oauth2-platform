package com.dev.auth_server.controller;

import java.util.regex.Pattern;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.dev.auth_server.user.User;
import com.dev.auth_server.user.UserRepository;

@Controller
public class RegisterController {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final String DEFAULT_ROLE = "USER";

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public RegisterController(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping("/register")
    public String form() {
        return "register";   // renders templates/register.html
    }

    @PostMapping("/register")
    public String register(@RequestParam String email,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           Model model) {
        String normalizedEmail = email.trim().toLowerCase();
        String error = validate(normalizedEmail, password, confirmPassword);

        if (error == null) {
            try {
                users.save(new User(normalizedEmail, encoder.encode(password), DEFAULT_ROLE));
                return "redirect:/login?registered";
            } catch (DataIntegrityViolationException e) {
                // two sign-ups with the same email at the same moment: the UNIQUE column decides
                error = "An account with this email already exists.";
            }
        }

        model.addAttribute("error", error);
        model.addAttribute("email", normalizedEmail);   // keep the email filled in
        return "register";
    }

    private String validate(String email, String password, String confirmPassword) {
        if (!EMAIL.matcher(email).matches()) {
            return "Please enter a valid email address.";
        }
        if (users.findByEmail(email).isPresent()) {
            return "An account with this email already exists.";
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.";
        }
        if (!password.equals(confirmPassword)) {
            return "Passwords do not match.";
        }
        return null;
    }
}