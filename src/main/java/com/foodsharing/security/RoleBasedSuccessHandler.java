package com.foodsharing.security;

import com.foodsharing.entity.enums.Role;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RoleBasedSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        CustomUserDetails details = (CustomUserDetails) authentication.getPrincipal();
        Role role = details.getUser().getRole();

        String redirectUrl = switch (role) {
            case ADMIN -> "/admin/dashboard";
            case DONOR -> "/donor/dashboard";
            case NGO -> "/ngo/dashboard";
            case VOLUNTEER -> "/volunteer/dashboard";
        };
        response.sendRedirect(request.getContextPath() + redirectUrl);
    }
}
