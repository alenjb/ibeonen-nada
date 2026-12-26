package com.ibeonennada.nada.number;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
class NumberControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void startsEmpty() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(model().attribute("games", hasSize(0)));
    }

    @Test
    void keepsDrawnNumbersInSession() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/numbers").param("count", "7").session(session).with(csrf())).andExpect(redirectedUrl("/"));
        mvc.perform(get("/").session(session)).andExpect(status().isOk())
                .andExpect(model().attribute("games", hasSize(7))).andExpect(model().attribute("count", 7));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "11", "abc"})
    void rejectsInvalidCount(String count) throws Exception {
        mvc.perform(post("/numbers").param("count", count).with(csrf())).andExpect(status().isBadRequest());
    }
}
