package com.ibeonennada.nada.auth;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibeonennada.nada.user.User;
import com.ibeonennada.nada.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        users.save(new User("lotto1", passwordEncoder.encode("password1"), null));
    }

    /** 시도 횟수가 테스트끼리 섞이지 않도록 접속 주소를 다르게 준다. */
    private static MockHttpServletRequestBuilder login(String address, String password) {
        return post("/login").param("dhLoginId", "lotto1").param("password", password).with(csrf())
                .with(request -> {
                    request.setRemoteAddr(address);
                    return request;
                });
    }

    @Test
    void logsInWithServicePassword() throws Exception {
        mvc.perform(login("192.0.2.1", "password1"))
                .andExpect(redirectedUrl("/")).andExpect(authenticated().withUsername("lotto1"));
    }

    @Test
    void rejectsWrongPassword() throws Exception {
        mvc.perform(login("192.0.2.2", "wrong")).andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
    }

    @Test
    void blocksEvenCorrectPasswordAfterRepeatedFailures() throws Exception {
        for (int i = 0; i < 5; i++) mvc.perform(login("192.0.2.3", "wrong"));
        mvc.perform(login("192.0.2.3", "password1"))
                .andExpect(redirectedUrl("/login?blocked")).andExpect(unauthenticated());
        mvc.perform(login("192.0.2.4", "password1")).andExpect(authenticated());
    }

    @Test
    void successResetsFailures() throws Exception {
        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 4; i++) mvc.perform(login("192.0.2.5", "wrong"));
            mvc.perform(login("192.0.2.5", "password1")).andExpect(authenticated());
        }
    }

    @Test
    void onlyLoginAndSignupAreOpenToAnonymousUsers() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/signup")).andExpect(status().isOk());
        mvc.perform(get("/css/app.css")).andExpect(status().isOk());
    }

    @Test
    void logsOut() throws Exception {
        mvc.perform(post("/logout").with(user("lotto1")).with(csrf()))
                .andExpect(redirectedUrl("/login?logout")).andExpect(unauthenticated());
    }

    @Test
    void expiredFormGoesBackToLogin() throws Exception {
        mvc.perform(post("/logout").with(user("lotto1"))).andExpect(redirectedUrl("/login?expired"));
    }
}
