package com.example.Crud_Operations.Controller;

import com.example.Crud_Operations.Entity.User;
import com.example.Crud_Operations.Repository.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserRepo repository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public AuthController(UserRepo repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/signup")
    public String signup(User user, RedirectAttributes redirectAttributes) {

        String username = normalize(user.getUsername());
        String email = normalize(user.getEmail());
        String password = normalize(user.getPassword());

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            redirectAttributes.addFlashAttribute("error",
                    "Username, email, and password are required.");
            return "redirect:/signup-page";
        }

        if (repository.existsByUsernameIgnoreCase(username)) {
            redirectAttributes.addFlashAttribute("error",
                    "Username already exists. Please choose another username.");
            return "redirect:/signup-page";
        }

        if (repository.existsByEmailIgnoreCase(email)) {
            redirectAttributes.addFlashAttribute("error",
                    "Email already exists. Please login or reset your password.");
            return "redirect:/signup-page";
        }

        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole("ROLE_EMPLOYEE");
        user.setResetToken(null);

        repository.save(user);

        redirectAttributes.addFlashAttribute("message",
                "Account created successfully. Please login.");

        return "redirect:/login-page";
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
