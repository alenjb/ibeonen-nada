package com.ibeonennada.nada.user;

import com.ibeonennada.nada.credential.CredentialException;
import com.ibeonennada.nada.credential.CredentialService;
import com.ibeonennada.nada.security.AttemptLimiter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SignupService {
    /** BCrypt가 처리할 수 있는 최대 길이 */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AttemptLimiter attemptLimiter;
    private final CredentialService credentials;
    private final TransactionTemplate transaction;
    private final String inviteCode;
    private final int maxUsers;

    public SignupService(UserRepository users,
                         PasswordEncoder passwordEncoder,
                         AttemptLimiter attemptLimiter,
                         CredentialService credentials,
                         TransactionTemplate transaction,
                         @Value("${INVITE_CODE:}") String inviteCode,
                         @Value("${MAX_USERS:2}") int maxUsers) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.attemptLimiter = attemptLimiter;
        this.credentials = credentials;
        this.transaction = transaction;
        this.inviteCode = inviteCode;
        this.maxUsers = maxUsers;
    }

    /**
     * 동시에 가입해도 인원 제한을 넘지 않도록 한 번에 하나씩 처리한다. 서버 한 대로 운영하는 것을 전제로 한다.
     *
     * @param lotteryPassword 저장에 동의했을 때만 넘긴다. 동의하지 않았으면 null
     */
    public synchronized void signup(String clientAddress, String suppliedInviteCode, String dhLoginId,
                                    String password, String email, String lotteryPassword) {
        checkInviteCode(clientAddress, suppliedInviteCode);
        if (users.count() >= maxUsers) throw new SignupException("가입 가능한 인원이 모두 찼습니다.");

        String loginId = dhLoginId == null ? "" : dhLoginId.trim();
        String normalizedEmail = email == null || email.isBlank() ? null : email.trim();
        validate(loginId, password, normalizedEmail);
        if (users.existsByDhLoginId(loginId)) throw new SignupException("이미 사용 중인 동행복권 아이디입니다.");

        if (lotteryPassword != null) validateLotteryPassword(lotteryPassword);

        User user = new User(loginId, passwordEncoder.encode(password), normalizedEmail);
        transaction.executeWithoutResult(status -> {
            users.save(user);
            if (lotteryPassword != null) credentials.save(user.getId(), lotteryPassword);
        });
    }

    private void checkInviteCode(String clientAddress, String supplied) {
        String key = "signup:" + clientAddress;
        if (!attemptLimiter.tryAcquire(key)) {
            throw new SignupException("시도가 너무 많아요. 15분 뒤에 다시 시도해 주세요.");
        }
        if (inviteCode.isBlank() || supplied == null || !MessageDigest.isEqual(
                inviteCode.getBytes(StandardCharsets.UTF_8), supplied.trim().getBytes(StandardCharsets.UTF_8))) {
            throw new SignupException("초대 코드가 올바르지 않습니다.");
        }
        attemptLimiter.reset(key);
    }

    private void validateLotteryPassword(String lotteryPassword) {
        try {
            credentials.validate(lotteryPassword);
        } catch (CredentialException exception) {
            throw new SignupException(exception.getMessage());
        }
    }

    private static void validate(String loginId, String password, String email) {
        if (loginId.isEmpty() || password == null || password.length() < 8) {
            throw new SignupException("아이디와 8자 이상 비밀번호를 입력해 주세요.");
        }
        if (loginId.length() > 100) throw new SignupException("아이디가 너무 깁니다.");
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new SignupException("비밀번호가 너무 깁니다. 영문 기준 72자까지 쓸 수 있어요.");
        }
        if (email != null && !EmailAddress.isValid(email)) throw new SignupException("이메일 주소를 확인해 주세요.");
    }
}
