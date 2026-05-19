package com.example.Crud_Operations.Service;

import com.example.Crud_Operations.Entity.User;
import com.example.Crud_Operations.Repository.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepo userRepo;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepo.findAllByUsernameIgnoreCaseOrderByIdDesc(normalize(username)).stream()
                .findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                List.of(new SimpleGrantedAuthority(normalizeRole(user.getRole())))
        );
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String normalizeRole(String role) {
        String normalizedRole = normalize(role);

        if (normalizedRole.isEmpty()) {
            return "ROLE_EMPLOYEE";
        }

        if ("USER".equalsIgnoreCase(normalizedRole) || "ROLE_USER".equalsIgnoreCase(normalizedRole)) {
            return "ROLE_EMPLOYEE";
        }

        return normalizedRole.startsWith("ROLE_")
                ? normalizedRole
                : "ROLE_" + normalizedRole;
    }
}
