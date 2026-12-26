package com.ibeonennada.nada.push;

import com.zerodeplibs.webpush.VAPIDKeyPair;
import com.zerodeplibs.webpush.VAPIDKeyPairs;
import com.zerodeplibs.webpush.key.PrivateKeySources;
import com.zerodeplibs.webpush.key.PublicKeySources;
import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;

/** 푸시 서비스에 이 서버를 증명하는 키. web-push 도구가 만드는 Base64URL 형식을 받는다. */
final class VapidKeys {
    private VapidKeys() {}

    static VAPIDKeyPair parse(String publicKey, String privateKey) {
        try {
            byte[] point = Base64.getUrlDecoder().decode(publicKey);
            byte[] scalar = Base64.getUrlDecoder().decode(privateKey);
            if (point.length != 65 || point[0] != 4 || scalar.length != 32) throw new IllegalArgumentException();

            AlgorithmParameters parameters = AlgorithmParameters.getInstance("EC");
            parameters.init(new ECGenParameterSpec("secp256r1"));
            ECParameterSpec curve = parameters.getParameterSpec(ECParameterSpec.class);
            KeyFactory factory = KeyFactory.getInstance("EC");
            ECPrivateKey secret = (ECPrivateKey) factory.generatePrivate(
                    new ECPrivateKeySpec(new BigInteger(1, scalar), curve));
            ECPublicKey open = (ECPublicKey) factory.generatePublic(new ECPublicKeySpec(new ECPoint(
                    new BigInteger(1, Arrays.copyOfRange(point, 1, 33)),
                    new BigInteger(1, Arrays.copyOfRange(point, 33, 65))), curve));
            if (!isPair(secret, open)) throw new IllegalArgumentException();
            return VAPIDKeyPairs.of(PrivateKeySources.ofECPrivateKey(secret), PublicKeySources.ofECPublicKey(open));
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            // 원래 예외에는 키의 일부가 들어 있을 수 있어 원인으로 넘기지 않는다
            throw new IllegalStateException("VAPID_PUBLIC_KEY와 VAPID_PRIVATE_KEY가 올바른 한 쌍이 아닙니다.");
        }
    }

    private static boolean isPair(ECPrivateKey secret, ECPublicKey open) throws GeneralSecurityException {
        Signature signer = Signature.getInstance("SHA256withECDSA");
        signer.initSign(secret);
        byte[] signature = signer.sign();
        signer.initVerify(open);
        return signer.verify(signature);
    }
}
