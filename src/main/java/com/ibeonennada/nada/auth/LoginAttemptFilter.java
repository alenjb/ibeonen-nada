package com.ibeonennada.nada.auth;

import com.ibeonennada.nada.security.AttemptLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/** 로그인 시도를 접속 주소별로 제한한다. 비밀번호를 확인하기 전에 동작해야 한다. */
public class LoginAttemptFilter extends OncePerRequestFilter {
    private static final RequestMatcher LOGIN =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/login");

    private final AttemptLimiter attemptLimiter;

    public LoginAttemptFilter(AttemptLimiter attemptLimiter) {
        this.attemptLimiter = attemptLimiter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (LOGIN.matches(request) && !attemptLimiter.tryAcquire(key(request))) {
            response.sendRedirect(request.getContextPath() + "/login?blocked");
            return;
        }
        chain.doFilter(request, response);
    }

    public void onLoginSuccess(HttpServletRequest request) {
        attemptLimiter.reset(key(request));
    }

    private static String key(HttpServletRequest request) {
        return "login:" + request.getRemoteAddr();
    }
}
