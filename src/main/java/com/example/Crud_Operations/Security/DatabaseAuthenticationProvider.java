package com.example.Crud_Operations.Security;

import com.example.Crud_Operations.Entity.User;
import com.example.Crud_Operations.Repository.UserRepo;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DatabaseAuthenticationProvider implements AuthenticationProvider {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    public DatabaseAuthenticationProvider(UserRepo userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String username = normalize(authentication.getName());
        String password = authentication.getCredentials() == null
                ? ""
                : authentication.getCredentials().toString();
        String requestedRole = resolveRequestedRole(authentication);

        List<User> users = userRepo.findAllByUsernameIgnoreCaseOrderByIdDesc(username);

        return users.stream()
                .filter(user -> user.getPassword() != null)
                .filter(user -> passwordEncoder.matches(password, user.getPassword()))
                .filter(user -> requestedRole.equals(normalizeRole(user.getRole())))
                .findFirst()
                .map(user -> new UsernamePasswordAuthenticationToken(
                        user.getUsername(),
                        null,
                        List.of(new SimpleGrantedAuthority(normalizeRole(user.getRole())))
                ))
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String resolveRequestedRole(Authentication authentication) {
        if (authentication.getDetails() instanceof LoginTypeAuthenticationDetails details
                && "ADMIN".equals(details.getLoginType())) {
            return "ROLE_ADMIN";
        }

        return "ROLE_EMPLOYEE";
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
