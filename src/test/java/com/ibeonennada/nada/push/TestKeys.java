package com.ibeonennada.nada.push;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

/** 실행할 때마다 새로 만드는 테스트용 P-256 키 */
record TestKeys(String publicKey, String privateKey) {
    static TestKeys generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"));
            KeyPair pair = generator.generateKeyPair();
            ECPublicKey open = (ECPublicKey) pair.getPublic();
            byte[] point = new byte[65];
            point[0] = 4;
            System.arraycopy(fixed(open.getW().getAffineX()), 0, point, 1, 32);
            System.arraycopy(fixed(open.getW().getAffineY()), 0, point, 33, 32);
            return new TestKeys(encode(point), encode(fixed(((ECPrivateKey) pair.getPrivate()).getS())));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] fixed(BigInteger value) {
        byte[] raw = value.toByteArray();
        byte[] result = new byte[32];
        int length = Math.min(raw.length, 32);
        System.arraycopy(raw, raw.length - length, result, 32 - length, length);
        return result;
    }
}
