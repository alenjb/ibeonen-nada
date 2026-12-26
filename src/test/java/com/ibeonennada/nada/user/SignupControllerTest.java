package com.ibeonennada.nada.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "INVITE_CODE=test-invite")
@AutoConfigureMockMvc
@Transactional
class SignupControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private static MockHttpServletRequestBuilder signup(String inviteCode) {
        return post("/signup").param("inviteCode", inviteCode)
                .param("dhLoginId", "lotto1").param("password", "password1");
    }

    @Test
    void redirectsToLoginAfterSignup() throws Exception {
        mvc.perform(signup("test-invite").with(csrf())).andExpect(redirectedUrl("/login?signup=success"));
        assertThat(users.existsByDhLoginId("lotto1")).isTrue();
    }

    @Test
    void showsFormAgainOnWrongInviteCode() throws Exception {
        mvc.perform(signup("wrong").with(csrf())).andExpect(status().isOk()).andExpect(view().name("signup"));
        assertThat(users.count()).isZero();
    }

    @Test
    void ignoresRequestWithoutCsrfToken() throws Exception {
        mvc.perform(signup("test-invite"));
        assertThat(users.count()).isZero();
    }
}
