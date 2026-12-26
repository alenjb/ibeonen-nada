package com.ibeonennada.nada.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class PushClientTest {
    private final TestKeys server = TestKeys.generate();

    @Test
    void sendsEncryptedMessageSignedByServer() throws Exception {
        AtomicReference<Headers> headers = new AtomicReference<>();
        AtomicReference<byte[]> body = new AtomicReference<>();
        HttpServer pushService = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        pushService.createContext("/", exchange -> {
            headers.set(exchange.getRequestHeaders());
            body.set(exchange.getRequestBody().readAllBytes());
            exchange.sendResponseHeaders(201, -1);
            exchange.close();
        });
        pushService.start();
        try {
            PushDevice device = new PushDevice("http://localhost:" + pushService.getAddress().getPort() + "/device");
            device.assign(1, TestKeys.generate().publicKey(), TestKeys.encode(new byte[16]));
            PushClient client = new PushClient(server.publicKey(), server.privateKey(), "mailto:test@example.com");
            assertThat(client.send(device, "secret-message")).isEqualTo(201);
        } finally {
            pushService.stop(0);
        }
        assertThat(headers.get().getFirst("Authorization")).startsWith("vapid t=").contains(server.publicKey());
        assertThat(headers.get().getFirst("Content-Encoding")).isEqualTo("aes128gcm");
        assertThat(headers.get().getFirst("TTL")).isEqualTo("86400");
        assertThat(new String(body.get(), StandardCharsets.ISO_8859_1)).doesNotContain("secret-message");
    }

    @Test
    void isUnavailableWithoutKeys() {
        assertThat(new PushClient("", "", "").isAvailable()).isFalse();
    }

    @Test
    void rejectsMismatchedOrBrokenKeys() {
        String message = "VAPID_PUBLIC_KEY와 VAPID_PRIVATE_KEY가 올바른 한 쌍이 아닙니다.";
        assertThatThrownBy(() -> new PushClient(server.publicKey(), TestKeys.generate().privateKey(), "mailto:a@b.c"))
                .hasMessage(message).hasNoCause();
        assertThatThrownBy(() -> new PushClient("broken!", "broken!", "mailto:a@b.c")).hasMessage(message).hasNoCause();
    }
}
