package com.ibeonennada.nada.credential;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class CredentialCipherTest {
    private final CredentialCipher cipher = new CredentialCipher(key(32));

    private static String key(int length) {
        return Base64.getEncoder().encodeToString(new byte[length]);
    }

    @Test
    void decryptsWhatItEncrypted() {
        CredentialCipher.Encrypted encrypted = cipher.encrypt(1, "비밀번호-pw");
        assertThat(new String(encrypted.ciphertext(), StandardCharsets.UTF_8)).doesNotContain("pw");
        assertThat(cipher.decrypt(1, encrypted)).isEqualTo("비밀번호-pw");
    }

    @Test
    void usesNewIvEveryTime() {
        assertThat(cipher.encrypt(1, "pw").iv()).isNotEqualTo(cipher.encrypt(1, "pw").iv());
    }

    @Test
    void cannotDecryptAsAnotherUserOrAfterTampering() {
        CredentialCipher.Encrypted encrypted = cipher.encrypt(1, "pw");
        assertThatThrownBy(() -> cipher.decrypt(2, encrypted)).isInstanceOf(IllegalStateException.class);
        encrypted.ciphertext()[0] ^= 1;
        assertThatThrownBy(() -> cipher.decrypt(1, encrypted)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsInvalidKeyWithoutRevealingIt() {
        assertThatThrownBy(() -> new CredentialCipher(key(16))).hasMessage("CREDENTIAL_KEY는 32바이트여야 합니다.");
        assertThatThrownBy(() -> new CredentialCipher("not base64!"))
                .hasMessage("CREDENTIAL_KEY는 Base64 형식이어야 합니다.").hasNoCause();
    }

    @Test
    void isUnavailableWithoutKey() {
        assertThat(new CredentialCipher("").isAvailable()).isFalse();
    }
}
