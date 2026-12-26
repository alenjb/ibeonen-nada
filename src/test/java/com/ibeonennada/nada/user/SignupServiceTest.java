package com.ibeonennada.nada.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class SignupServiceTest {
    @Autowired UserRepository users;

    @Test
    @Transactional
    void signupRejectsWrongInviteCodeAndStoresBcryptPassword() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-26T00:00:00Z"), ZoneOffset.UTC);
        SignupService wrongService = new SignupService(users, "secret", 2, clock);
        assertThatThrownBy(() -> wrongService.signup("wrong", "lotto1", "password1", null))
                .isInstanceOf(SignupException.class);

        SignupService service = new SignupService(users, "secret", 2, clock);
        service.signup("secret", "lotto1", "password1", "lotto@example.com");

        User saved = users.findByDhLoginId("lotto1").orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2a$");
    }

    @Test
    @Transactional
    void signupRejectsWhenUserLimitIsReached() {
        users.save(new User("one", "hash", null));
        users.save(new User("two", "hash", null));
        SignupService service = new SignupService(users, "secret", 2,
                Clock.fixed(Instant.parse("2026-12-26T00:00:00Z"), ZoneOffset.UTC));
        assertThatThrownBy(() -> service.signup("secret", "three", "password1", null))
                .isInstanceOf(SignupException.class)
                .hasMessage("가입 가능한 인원이 모두 찼습니다.");
    }
}
