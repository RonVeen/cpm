package com.ronveen.pipeline.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class CsrfModelAdvice {

    @ModelAttribute("csrfToken")
    public String csrfToken(HttpServletRequest request) {
        CsrfToken token = resolveCsrfToken(request);
        return (token == null) ? null : token.getToken();
    }

    @ModelAttribute("csrfHeaderName")
    public String csrfHeaderName(HttpServletRequest request) {
        CsrfToken token = resolveCsrfToken(request);
        return (token == null) ? null : token.getHeaderName();
    }

    @ModelAttribute("csrfParameterName")
    public String csrfParameterName(HttpServletRequest request) {
        CsrfToken token = resolveCsrfToken(request);
        return (token == null) ? null : token.getParameterName();
    }

    private static CsrfToken resolveCsrfToken(HttpServletRequest request) {
        Object attr = request.getAttribute(CsrfToken.class.getName());
        if (attr instanceof CsrfToken token) {
            return token;
        }
        Object fallback = request.getAttribute("_csrf");
        return (fallback instanceof CsrfToken token) ? token : null;
    }
}
