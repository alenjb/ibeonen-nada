package com.ibeonennada.nada.notification;

import com.ibeonennada.nada.user.User;

public interface NotificationSender {
    NotificationChannel channel();

    /** 서버 설정이 되어 있고 사용자가 이 알림을 켰는지 */
    boolean canSend(User user);

    /** @throws RuntimeException 보내지 못했을 때. 다음 확인 때 다시 시도한다. */
    void send(User user, DrawMessage message);
}
