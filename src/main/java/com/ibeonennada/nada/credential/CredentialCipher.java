package com.ibeonennada.nada.credential;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 동행복권 비밀번호를 AES-256-GCM으로 암호화한다. 키는 환경 변수 CREDENTIAL_KEY로만 받는다. */
@Component
public class CredentialCipher {
    static final int KEY_VERSION = 1;
    private static final int KEY_BYTES = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKey key;

    public CredentialCipher(@Value("${CREDENTIAL_KEY:}") String encodedKey) {
        this.key = encodedKey.isBlank() ? null : parseKey(encodedKey.trim());
    }

    /** 키가 없어도 서비스는 실행되며, 비밀번호 저장만 쓸 수 없다. */
    public boolean isAvailable() {
        return key != null;
    }

    public Encrypted encrypt(long userId, String plaintext) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        byte[] ciphertext = run(Cipher.ENCRYPT_MODE, userId, iv, plaintext.getBytes(StandardCharsets.UTF_8));
        return new Encrypted(ciphertext, iv, KEY_VERSION);
    }

    public String decrypt(long userId, Encrypted encrypted) {
        if (encrypted.keyVersion() != KEY_VERSION) throw new IllegalStateException("알 수 없는 암호화 키 버전입니다.");
        return new String(run(Cipher.DECRYPT_MODE, userId, encrypted.iv(), encrypted.ciphertext()),
                StandardCharsets.UTF_8);
    }

    /** 사용자 id를 함께 인증해, 다른 사용자의 행으로 옮긴 암호문은 풀리지 않게 한다. */
    private byte[] run(int mode, long userId, byte[] iv, byte[] input) {
        if (key == null) throw new IllegalStateException("CREDENTIAL_KEY가 설정되지 않았습니다.");
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(ByteBuffer.allocate(Long.BYTES).putLong(userId).array());
            return cipher.doFinal(input);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("동행복권 비밀번호를 암호화하거나 복호화하지 못했습니다.", exception);
        }
    }

    private static SecretKey parseKey(String encodedKey) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(encodedKey);
        } catch (IllegalArgumentException exception) {
            // 원래 예외에는 키의 일부가 들어 있을 수 있어 원인으로 넘기지 않는다
            throw new IllegalStateException("CREDENTIAL_KEY는 Base64 형식이어야 합니다.");
        }
        if (bytes.length != KEY_BYTES) throw new IllegalStateException("CREDENTIAL_KEY는 32바이트여야 합니다.");
        return new SecretKeySpec(bytes, "AES");
    }

    public record Encrypted(byte[] ciphertext, byte[] iv, int keyVersion) {}
}
