package com.example.Crud_Operations.Security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AuthenticationDetailsSource;
import org.springframework.stereotype.Component;

@Component
public class LoginTypeAuthenticationDetailsSource implements AuthenticationDetailsSource<HttpServletRequest, LoginTypeAuthenticationDetails> {

    @Override
    public LoginTypeAuthenticationDetails buildDetails(HttpServletRequest request) {
        return new LoginTypeAuthenticationDetails(request);
    }
}
