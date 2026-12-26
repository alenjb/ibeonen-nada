package com.ibeonennada.nada.credential;

import java.time.Clock;
import org.springframework.stereotype.Service;

/** 사용자가 저장에 동의한 동행복권 비밀번호만 다룬다. */
@Service
public class CredentialService {
    private static final int MAX_LENGTH = 100;

    private final LotteryCredentialRepository credentials;
    private final CredentialCipher cipher;
    private final Clock clock;

    public CredentialService(LotteryCredentialRepository credentials, CredentialCipher cipher, Clock clock) {
        this.credentials = credentials;
        this.cipher = cipher;
        this.clock = clock;
    }

    /** 저장할 수 없는 값이면 예외를 던진다. */
    public void validate(String lotteryPassword) {
        if (!cipher.isAvailable()) throw new CredentialException("지금은 동행복권 비밀번호를 저장할 수 없어요.");
        if (lotteryPassword == null || lotteryPassword.isBlank()) {
            throw new CredentialException("저장할 동행복권 비밀번호를 입력해 주세요.");
        }
        if (lotteryPassword.length() > MAX_LENGTH) throw new CredentialException("동행복권 비밀번호가 너무 깁니다.");
    }

    public void save(long userId, String lotteryPassword) {
        validate(lotteryPassword);
        credentials.save(new LotteryCredential(userId, cipher.encrypt(userId, lotteryPassword), clock.instant()));
    }

    public void delete(long userId) {
        credentials.deleteById(userId);
    }

    public boolean isSaved(long userId) {
        return credentials.existsById(userId);
    }
}
