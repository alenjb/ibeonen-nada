package com.ibeonennada.nada.push;

import com.zerodeplibs.webpush.PushSubscription;
import com.zerodeplibs.webpush.VAPIDKeyPair;
import com.zerodeplibs.webpush.httpclient.StandardHttpClientRequestPreparer;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 암호화한 메시지를 브라우저 회사의 푸시 서비스로 보낸다. */
@Component
public class PushClient {
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final VAPIDKeyPair keys;
    private final String publicKey;
    private final String subject;

    public PushClient(@Value("${VAPID_PUBLIC_KEY:}") String publicKey,
                      @Value("${VAPID_PRIVATE_KEY:}") String privateKey,
                      @Value("${VAPID_SUBJECT:}") String subject) {
        boolean configured = !publicKey.isBlank() && !privateKey.isBlank() && !subject.isBlank();
        this.publicKey = publicKey.trim();
        this.subject = subject.trim();
        this.keys = configured ? VapidKeys.parse(this.publicKey, privateKey.trim()) : null;
    }

    /** 키가 없어도 서비스는 실행되며, 웹 푸시만 쓸 수 없다. */
    public boolean isAvailable() {
        return keys != null;
    }

    public String publicKey() {
        return publicKey;
    }

    /** @return 푸시 서비스의 HTTP 상태 코드 */
    public int send(PushDevice device, String payload) throws IOException, InterruptedException {
        PushSubscription.Keys deviceKeys = new PushSubscription.Keys();
        deviceKeys.setP256dh(device.getP256dh());
        deviceKeys.setAuth(device.getAuth());
        PushSubscription subscription = new PushSubscription();
        subscription.setEndpoint(device.getEndpoint());
        subscription.setKeys(deviceKeys);

        HttpRequest request = StandardHttpClientRequestPreparer.getBuilder()
                .pushSubscription(subscription)
                .vapidJWTExpiresAfter(15, TimeUnit.MINUTES)
                .vapidJWTSubject(subject)
                .pushMessage(payload)
                .ttl(1, TimeUnit.DAYS)
                .urgencyNormal()
                .build(keys)
                .toRequestBuilder().timeout(Duration.ofSeconds(10)).build();
        return httpClient.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
