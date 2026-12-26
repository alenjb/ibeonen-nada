package com.ibeonennada.nada.notification;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByUserIdAndDrawNoAndChannel(long userId, int drawNo, NotificationChannel channel);
}
