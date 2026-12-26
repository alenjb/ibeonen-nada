package com.ibeonennada.nada.config;

import com.ibeonennada.nada.auth.LoginAttemptFilter;
import com.ibeonennada.nada.security.AttemptLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AttemptLimiter attemptLimiter) throws Exception {
        LoginAttemptFilter loginAttemptFilter = new LoginAttemptFilter(attemptLimiter);
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/signup", "/error", "/css/**", "/js/**",
                                "/icons/**", "/manifest.webmanifest", "/sw.js").permitAll()
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("dhLoginId")
                        .successHandler((request, response, authentication) -> {
                            loginAttemptFilter.onLoginSuccess(request);
                            response.sendRedirect(request.getContextPath() + "/");
                        }))
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                // 화면을 오래 열어 두어 세션이 끝나면 CSRF 토큰이 맞지 않으므로 다시 로그인하게 한다
                .exceptionHandling(handler -> handler.accessDeniedHandler((request, response, exception) ->
                        response.sendRedirect(request.getContextPath() + "/login?expired")))
                .addFilterBefore(loginAttemptFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
