package com.example.Crud_Operations.Controller;

import com.example.Crud_Operations.Entity.User;
import com.example.Crud_Operations.Repository.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class ResetPasswordController {

    @Autowired
    private UserRepo repo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/reset-password")
    public String showResetPage(@RequestParam String token, Model model) {

        model.addAttribute("token", token);
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@RequestParam String token,
                                @RequestParam String password) {

        User user = repo.findByResetToken(token).orElse(null);

        if (user != null) {

            user.setPassword(passwordEncoder.encode(password));
            user.setResetToken(null);

            repo.save(user);
        }

        return "redirect:/login-page";
    }
}