package com.ibeonennada.nada.push;

import com.ibeonennada.nada.user.UserRepository;
import java.net.URI;
import java.security.Principal;
import java.util.Base64;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/settings/push")
public class PushController {
    /** 서버가 임의의 주소로 요청을 보내지 않도록, 알려진 브라우저의 푸시 서비스만 받는다. */
    private static final List<String> PUSH_SERVICES = List.of(
            "fcm.googleapis.com", "push.services.mozilla.com", "push.apple.com", "notify.windows.com");

    private final PushDeviceRepository devices;
    private final PushClient client;
    private final UserRepository users;

    public PushController(PushDeviceRepository devices, PushClient client, UserRepository users) {
        this.devices = devices;
        this.client = client;
        this.users = users;
    }

    /** 이 기기의 알림이 지금 로그인한 사용자에게 연결되어 있는지 */
    @PostMapping("/status")
    public boolean status(@RequestParam String endpoint, Principal principal) {
        return devices.existsByEndpointAndUserId(endpoint, userId(principal));
    }

    /** 같은 기기를 다른 사용자가 쓰고 있었다면 지금 사용자로 바꾼다. */
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void subscribe(@RequestParam String endpoint, @RequestParam String p256dh, @RequestParam String auth,
                          Principal principal) {
        if (!client.isAvailable() || !isPushService(endpoint) || !hasLength(p256dh, 65) || !hasLength(auth, 16)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        PushDevice device = devices.findByEndpoint(endpoint).orElseGet(() -> new PushDevice(endpoint));
        device.assign(userId(principal), p256dh, auth);
        devices.save(device);
    }

    @PostMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@RequestParam String endpoint, Principal principal) {
        devices.deleteByEndpointAndUserId(endpoint, userId(principal));
    }

    private long userId(Principal principal) {
        return users.getCurrent(principal).getId();
    }

    static boolean isPushService(String endpoint) {
        if (endpoint.length() > 1000) return false;
        try {
            URI uri = URI.create(endpoint);
            String host = uri.getHost();
            return "https".equals(uri.getScheme()) && host != null && uri.getPort() == -1
                    && uri.getUserInfo() == null
                    && PUSH_SERVICES.stream().anyMatch(service -> host.equals(service) || host.endsWith("." + service));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static boolean hasLength(String base64Url, int bytes) {
        try {
            return Base64.getUrlDecoder().decode(base64Url).length == bytes;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
