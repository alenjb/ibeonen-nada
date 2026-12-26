package com.ibeonennada.nada.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ibeonennada.nada.credential.CredentialCipher;
import com.ibeonennada.nada.credential.CredentialService;
import com.ibeonennada.nada.credential.LotteryCredentialRepository;
import com.ibeonennada.nada.security.AttemptLimiter;
import java.time.Clock;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Transactional
class SignupServiceTest {
    private static final String IP = "192.0.2.1";

    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired LotteryCredentialRepository credentials;
    @Autowired TransactionTemplate transaction;
    private SignupService service;

    private SignupService newService(String inviteCode) {
        String key = Base64.getEncoder().encodeToString(new byte[32]);
        CredentialService credentialService =
                new CredentialService(credentials, new CredentialCipher(key), Clock.systemUTC());
        return new SignupService(users, passwordEncoder, new AttemptLimiter(Clock.systemUTC()),
                credentialService, transaction, inviteCode, 2);
    }

    @BeforeEach
    void setUp() {
        service = newService("secret");
    }

    @Test
    void storesBcryptPassword() {
        service.signup(IP, "secret", " lotto1 ", "password1", "lotto@example.com", null);

        User saved = users.findByDhLoginId("lotto1").orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2a$");
        assertThat(passwordEncoder.matches("password1", saved.getPasswordHash())).isTrue();
    }

    @Test
    void savesLotteryPasswordOnlyWithConsent() {
        service.signup(IP, "secret", "lotto1", "password1", null, null);
        service.signup(IP, "secret", "lotto2", "password1", null, "lottery-pw");

        assertThat(credentials.existsById(users.findByDhLoginId("lotto1").orElseThrow().getId())).isFalse();
        assertThat(credentials.existsById(users.findByDhLoginId("lotto2").orElseThrow().getId())).isTrue();
    }

    @Test
    void doesNotCreateUserWhenConsentedPasswordIsMissing() {
        assertThatThrownBy(() -> service.signup(IP, "secret", "lotto1", "password1", null, ""))
                .isInstanceOf(SignupException.class).hasMessage("저장할 동행복권 비밀번호를 입력해 주세요.");
        assertThat(users.count()).isZero();
    }

    @Test
    void rejectsWrongInviteCode() {
        assertRejected("wrong", "lotto1", "password1", "초대 코드가 올바르지 않습니다.");
        assertThat(users.count()).isZero();
    }

    @Test
    void rejectsEveryoneWhenInviteCodeIsNotConfigured() {
        service = newService("");
        assertRejected("", "lotto1", "password1", "초대 코드가 올바르지 않습니다.");
    }

    @Test
    void changingLoginIdDoesNotBypassInviteCodeLimit() {
        for (int i = 0; i < 5; i++) assertRejected("wrong", "lotto" + i, "password1", "초대 코드가 올바르지 않습니다.");
        assertRejected("secret", "lotto9", "password1", "시도가 너무 많아요. 15분 뒤에 다시 시도해 주세요.");
    }

    @Test
    void rejectsWhenUserLimitIsReached() {
        users.save(new User("one", "hash", null));
        users.save(new User("two", "hash", null));
        assertRejected("secret", "three", "password1", "가입 가능한 인원이 모두 찼습니다.");
    }

    @Test
    void rejectsInvalidInput() {
        assertRejected("secret", "lotto1", "short", "아이디와 8자 이상 비밀번호를 입력해 주세요.");
        assertRejected("secret", "a".repeat(101), "password1", "아이디가 너무 깁니다.");
        assertRejected("secret", "lotto1", "a".repeat(73), "비밀번호가 너무 깁니다. 영문 기준 72자까지 쓸 수 있어요.");
    }

    @Test
    void rejectsInvalidEmail() {
        assertThatThrownBy(() -> service.signup(IP, "secret", "lotto1", "password1", "a@b.com, c@d.com", null))
                .isInstanceOf(SignupException.class).hasMessage("이메일 주소를 확인해 주세요.");
    }

    private void assertRejected(String code, String loginId, String password, String message) {
        assertThatThrownBy(() -> service.signup(IP, code, loginId, password, null, null))
                .isInstanceOf(SignupException.class).hasMessage(message);
    }
}
