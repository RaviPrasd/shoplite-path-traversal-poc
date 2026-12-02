package com.shoplite.demo.documents;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.security.Principal;

/**
 * Registered for /account/** in WebMvcConfig. Allows a "file" parameter only when it exactly
 * matches a filename that DocumentCatalog assigns to the authenticated user.
 */
@Component
public class DocumentAccessInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String[] values = request.getParameterValues("file");
        if (values == null) {
            return true; // endpoint does not take a document
        }

        Principal principal = request.getUserPrincipal();
        // Exactly one value: Spring joins repeated parameters with commas when binding to String,
        // so the guard must not approve the first value while the controller receives another.
        boolean allowed = principal != null
                && values.length == 1
                && DocumentCatalog.isOwnedBy(principal.getName(), values[0]);

        if (!allowed) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":\"file not permitted\"}");
            return false;
        }
        return true;
    }
}
