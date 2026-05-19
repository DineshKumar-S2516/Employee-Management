package com.example.Crud_Operations.Security;

import com.example.Crud_Operations.Entity.User;
import com.example.Crud_Operations.Repository.UserRepo;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseAuthenticationProviderTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final UserRepo userRepo = mock(UserRepo.class);
    private final DatabaseAuthenticationProvider provider =
            new DatabaseAuthenticationProvider(userRepo, passwordEncoder);

    @Test
    void authenticatesMatchingPasswordWhenUsernameHasDuplicateRows() {
        User oldUser = user(1L, "dinesh", "old-password", "USER");
        User matchingUser = user(2L, "dinesh", "correct-password", "USER");

        when(userRepo.findAllByUsernameIgnoreCaseOrderByIdDesc("dinesh"))
                .thenReturn(List.of(matchingUser, oldUser));

        var authentication = provider.authenticate(
                new UsernamePasswordAuthenticationToken(" dinesh ", "correct-password")
        );

        assertEquals("dinesh", authentication.getName());
        assertEquals("ROLE_EMPLOYEE",
                authentication.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void authenticatesAdminOnlyWhenAdminModeIsSelected() {
        User admin = user(1L, "admin", "correct-password", "ADMIN");

        when(userRepo.findAllByUsernameIgnoreCaseOrderByIdDesc("admin"))
                .thenReturn(List.of(admin));

        var loginDetails = mock(LoginTypeAuthenticationDetails.class);
        when(loginDetails.getLoginType()).thenReturn("ADMIN");

        var loginRequest = new UsernamePasswordAuthenticationToken("admin", "correct-password");
        loginRequest.setDetails(loginDetails);

        var authentication = provider.authenticate(loginRequest);

        assertEquals("ROLE_ADMIN",
                authentication.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void rejectsEmployeeCredentialsOnAdminMode() {
        User employee = user(1L, "dinesh", "correct-password", "EMPLOYEE");

        when(userRepo.findAllByUsernameIgnoreCaseOrderByIdDesc("dinesh"))
                .thenReturn(List.of(employee));

        var loginDetails = mock(LoginTypeAuthenticationDetails.class);
        when(loginDetails.getLoginType()).thenReturn("ADMIN");

        var loginRequest = new UsernamePasswordAuthenticationToken("dinesh", "correct-password");
        loginRequest.setDetails(loginDetails);

        assertThrows(BadCredentialsException.class, () ->
                provider.authenticate(loginRequest)
        );
    }

    @Test
    void rejectsBadPasswordWithoutThrowingInternalAuthenticationError() {
        User user = user(1L, "dinesh", "correct-password", "USER");

        when(userRepo.findAllByUsernameIgnoreCaseOrderByIdDesc("dinesh"))
                .thenReturn(List.of(user));

        assertThrows(BadCredentialsException.class, () ->
                provider.authenticate(
                        new UsernamePasswordAuthenticationToken("dinesh", "wrong-password")
                )
        );
    }

    private User user(Long id, String username, String password, String role) {
        return new User(
                id,
                username,
                passwordEncoder.encode(password),
                username + "@example.com",
                role,
                null
        );
    }
}
