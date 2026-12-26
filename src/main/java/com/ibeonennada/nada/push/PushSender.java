package com.ibeonennada.nada.push;

import com.ibeonennada.nada.notification.DrawMessage;
import com.ibeonennada.nada.notification.NotificationChannel;
import com.ibeonennada.nada.notification.NotificationSender;
import com.ibeonennada.nada.user.User;
import java.io.IOException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class PushSender implements NotificationSender {
    private static final Logger log = LoggerFactory.getLogger(PushSender.class);

    private final PushClient client;
    private final PushDeviceRepository devices;
    private final JsonMapper jsonMapper;

    public PushSender(PushClient client, PushDeviceRepository devices, JsonMapper jsonMapper) {
        this.client = client;
        this.devices = devices;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.PUSH;
    }

    @Override
    public boolean canSend(User user) {
        return client.isAvailable() && devices.existsByUserId(user.getId());
    }

    /** 켜 둔 기기 모두에 보낸다. 한 대라도 받으면 성공으로 보고, 구독이 끝난 기기는 지운다. */
    @Override
    public void send(User user, DrawMessage message) {
        String payload = jsonMapper.writeValueAsString(Map.of("title", message.title(), "body", message.summary()));
        int delivered = 0;
        for (PushDevice device : devices.findByUserId(user.getId())) {
            int status = send(device, payload);
            if (status >= 200 && status < 300) {
                delivered++;
            } else if (status == 404 || status == 410) {
                devices.delete(device);
            } else {
                log.warn("푸시 서비스가 기기 {}의 알림을 거절했습니다: {}", device.getId(), status);
            }
        }
        if (delivered == 0) throw new IllegalStateException("푸시를 받은 기기가 없습니다.");
    }

    private int send(PushDevice device, String payload) {
        try {
            return client.send(device, payload);
        } catch (IOException | RuntimeException exception) {
            log.warn("기기 {}에 푸시를 보내지 못했습니다: {}", device.getId(), exception.getClass().getSimpleName());
            return 0;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return 0;
        }
    }
}
