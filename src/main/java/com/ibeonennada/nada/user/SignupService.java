package com.ibeonennada.nada.user;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SignupService {
    private final UserRepository users;
    private final String inviteCode;
    private final int maxUsers;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Clock clock;
    private final Map<String, FailureWindow> failures = new ConcurrentHashMap<>();

    public SignupService(UserRepository users,
                         @Value("${INVITE_CODE:}") String inviteCode,
                         @Value("${MAX_USERS:2}") int maxUsers,
                         Clock clock) {
        this.users = users;
        this.inviteCode = inviteCode;
        this.maxUsers = maxUsers;
        this.clock = clock;
    }

    @Transactional
    public void signup(String suppliedInviteCode, String dhLoginId, String password, String email) {
        String key = dhLoginId == null ? "anonymous" : dhLoginId.trim().toLowerCase();
        if (isBlocked(key)) throw new SignupException("잠시 후 다시 시도해 주세요.");
        if (inviteCode.isBlank() || !inviteCode.equals(suppliedInviteCode)) {
            recordFailure(key);
            throw new SignupException("초대 코드가 올바르지 않습니다.");
        }
        if (users.count() >= maxUsers) throw new SignupException("가입 가능한 인원이 모두 찼습니다.");
        String normalizedId = dhLoginId == null ? "" : dhLoginId.trim();
        if (normalizedId.isBlank() || password == null || password.length() < 8) {
            throw new SignupException("아이디와 8자 이상 비밀번호를 입력해 주세요.");
        }
        if (users.existsByDhLoginId(normalizedId)) {
            recordFailure(key);
            throw new SignupException("이미 사용 중인 동행복권 아이디입니다.");
        }
        users.save(new User(normalizedId, passwordEncoder.encode(password),
                email == null || email.isBlank() ? null : email.trim()));
        failures.remove(key);
    }

    private boolean isBlocked(String key) {
        FailureWindow window = failures.get(key);
        return window != null && window.count >= 5
                && Duration.between(window.startedAt, clock.instant()).compareTo(Duration.ofMinutes(15)) < 0;
    }

    private void recordFailure(String key) {
        Instant now = clock.instant();
        failures.compute(key, (ignored, window) -> {
            if (window == null || Duration.between(window.startedAt, now).compareTo(Duration.ofMinutes(15)) >= 0) {
                return new FailureWindow(now, 1);
            }
            return new FailureWindow(window.startedAt, window.count + 1);
        });
    }

    private record FailureWindow(Instant startedAt, int count) {}
}
