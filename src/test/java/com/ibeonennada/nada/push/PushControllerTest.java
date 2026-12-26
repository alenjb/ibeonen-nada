package com.ibeonennada.nada.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibeonennada.nada.notification.DrawMessage;
import com.ibeonennada.nada.user.User;
import com.ibeonennada.nada.user.UserRepository;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PushControllerTest {
    private static final String ENDPOINT = "https://fcm.googleapis.com/fcm/send/device-1";
    private static final DrawMessage MESSAGE = new DrawMessage("제목", "요약", "본문");

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PushDeviceRepository devices;
    @Autowired PushSender sender;
    @MockitoBean PushClient client;
    private User first;
    private User second;

    @BeforeEach
    void setUp() {
        first = users.save(new User("lotto1", "hash", null));
        second = users.save(new User("lotto2", "hash", null));
        when(client.isAvailable()).thenReturn(true);
    }

    private ResultActions request(String path, User user, String endpoint) throws Exception {
        return mvc.perform(post("/settings/push" + path).with(user(user.getDhLoginId())).with(csrf())
                .param("endpoint", endpoint)
                .param("p256dh", TestKeys.encode(new byte[65])).param("auth", TestKeys.encode(new byte[16])));
    }

    @Test
    void movesDeviceToLastUserAndDeletesOnlyOwn() throws Exception {
        request("", first, ENDPOINT).andExpect(status().isNoContent());
        request("", second, ENDPOINT).andExpect(status().isNoContent());
        assertThat(devices.count()).isEqualTo(1);
        request("/status", first, ENDPOINT).andExpect(content().string("false"));
        request("/status", second, ENDPOINT).andExpect(content().string("true"));

        request("/delete", first, ENDPOINT);
        assertThat(devices.count()).isEqualTo(1);
        request("/delete", second, ENDPOINT);
        assertThat(devices.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://fcm.googleapis.com/a", "https://localhost/a", "https://evil-fcm.googleapis.com.example.com/a",
            "https://notpush.apple.com/a", "https://fcm.googleapis.com:8443/a", "https://a@fcm.googleapis.com/a", "no url"})
    void rejectsUnknownPushServices(String endpoint) throws Exception {
        request("", first, endpoint).andExpect(status().isBadRequest());
        assertThat(devices.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://fcm.googleapis.com/a", "https://updates.push.services.mozilla.com/wpush/v2/a",
            "https://web.push.apple.com/a", "https://wns2-par02p.notify.windows.com/w/?token=a"})
    void acceptsKnownPushServices(String endpoint) {
        assertThat(PushController.isPushService(endpoint)).isTrue();
    }

    @Test
    void succeedsWhenAnyDeviceReceivesAndForgetsExpiredDevices() throws Exception {
        request("", first, ENDPOINT + "-ok");
        request("", first, ENDPOINT + "-gone");
        request("", first, ENDPOINT + "-error");
        when(client.send(argThat(device -> device != null && device.getEndpoint().endsWith("-ok")), anyString())).thenReturn(201);
        when(client.send(argThat(device -> device != null && device.getEndpoint().endsWith("-gone")), anyString())).thenReturn(410);
        when(client.send(argThat(device -> device != null && device.getEndpoint().endsWith("-error")), anyString()))
                .thenThrow(new IOException());

        sender.send(first, MESSAGE);
        assertThat(devices.findByUserId(first.getId())).extracting(PushDevice::getEndpoint)
                .containsExactlyInAnyOrder(ENDPOINT + "-ok", ENDPOINT + "-error");
    }

    @Test
    void failsWhenNoDeviceReceives() throws Exception {
        request("", first, ENDPOINT);
        when(client.send(any(), anyString())).thenReturn(500);
        assertThatThrownBy(() -> sender.send(first, MESSAGE)).isInstanceOf(IllegalStateException.class);
        assertThat(sender.canSend(first)).isTrue();
        assertThat(sender.canSend(second)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/manifest.webmanifest", "/sw.js", "/icons/icon-192.png"})
    void servesAppFilesWithoutLogin(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk());
    }
}
