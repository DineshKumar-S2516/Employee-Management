package com.example.Crud_Operations.Security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

public class LoginTypeAuthenticationDetails extends WebAuthenticationDetails {

    private final String loginType;

    public LoginTypeAuthenticationDetails(HttpServletRequest request) {
        super(request);
        this.loginType = normalizeLoginType(request.getParameter("loginType"));
    }

    public String getLoginType() {
        return loginType;
    }

    private String normalizeLoginType(String value) {
        return "ADMIN".equalsIgnoreCase(value) ? "ADMIN" : "EMPLOYEE";
    }
}
