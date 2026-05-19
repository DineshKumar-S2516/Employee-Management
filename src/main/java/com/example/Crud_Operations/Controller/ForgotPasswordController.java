package com.example.Crud_Operations.Controller;

import com.example.Crud_Operations.Entity.User;
import com.example.Crud_Operations.Repository.UserRepo;
import com.example.Crud_Operations.Service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
public class ForgotPasswordController {

    private final UserRepo repo;
    private final EmailService emailService;

    @Autowired
    public ForgotPasswordController(UserRepo repo, EmailService emailService) {
        this.repo = repo;
        this.emailService = emailService;
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "forgot-password";
    }

    @PostMapping("/send-reset-link")
    public String sendResetLink(@RequestParam String email,
                                RedirectAttributes redirectAttributes) {

        String normalizedEmail = email == null ? "" : email.trim();
        User user = repo.findFirstByEmailIgnoreCaseOrderByIdDesc(normalizedEmail).orElse(null);

        if (user != null) {
            String token = UUID.randomUUID().toString();
            user.setResetToken(token);
            repo.save(user);

            String link = "http://localhost:8080/reset-password?token=" + token;

            System.out.println("Sending reset email to: " + normalizedEmail);
            boolean sent = emailService.sendResetEmail(normalizedEmail, link);

            if (!sent) {
                user.setResetToken(null);
                repo.save(user);

                redirectAttributes.addFlashAttribute("error",
                        "Could not send reset email. Please check the mail app password.");
                return "redirect:/login-page";
            }

            redirectAttributes.addFlashAttribute("message",
                    "Reset link sent to your email!");
        } else {
            redirectAttributes.addFlashAttribute("error",
                    "Email not registered!");
        }

        return "redirect:/login-page";
    }
}
