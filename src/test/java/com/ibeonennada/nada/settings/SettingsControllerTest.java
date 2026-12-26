package com.ibeonennada.nada.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

import com.ibeonennada.nada.credential.CredentialService;
import com.ibeonennada.nada.user.User;
import com.ibeonennada.nada.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** 키는 0으로만 채운 테스트 전용 값이다. */
@SpringBootTest(properties = "CREDENTIAL_KEY=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@AutoConfigureMockMvc
@Transactional
@WithMockUser("lotto1")
class SettingsControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired CredentialService credentials;
    private long userId;

    @BeforeEach
    void setUp() {
        userId = users.save(new User("lotto1", "hash", null)).getId();
    }

    @Test
    void savesAndThenDeletesCredential() throws Exception {
        mvc.perform(post("/settings/credential").with(csrf())
                        .param("saveCredential", "true").param("lotteryPassword", "lottery-pw"))
                .andExpect(redirectedUrl("/settings"));
        assertThat(credentials.isSaved(userId)).isTrue();
        mvc.perform(get("/settings")).andExpect(model().attribute("credentialSaved", true));

        mvc.perform(post("/settings/credential").with(csrf())).andExpect(redirectedUrl("/settings"));
        assertThat(credentials.isSaved(userId)).isFalse();
    }

    @Test
    void turnsEmailOnAndOff() throws Exception {
        mvc.perform(post("/settings/email").with(csrf()).param("emailEnabled", "true").param("email", "a@example.com"));
        assertThat(users.findById(userId).orElseThrow().getEmail()).isEqualTo("a@example.com");

        mvc.perform(post("/settings/email").with(csrf()).param("emailEnabled", "true").param("email", "wrong"))
                .andExpect(flash().attribute("emailError", "이메일 주소를 확인해 주세요."));
        assertThat(users.findById(userId).orElseThrow().getEmail()).isEqualTo("a@example.com");

        mvc.perform(post("/settings/email").with(csrf()));
        assertThat(users.findById(userId).orElseThrow().getEmail()).isNull();
    }

    @Test
    void requiresPasswordToSave() throws Exception {
        mvc.perform(post("/settings/credential").with(csrf()).param("saveCredential", "true"))
                .andExpect(flash().attribute("error", "저장할 동행복권 비밀번호를 입력해 주세요."));
        assertThat(credentials.isSaved(userId)).isFalse();
    }
}
