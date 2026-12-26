package com.ibeonennada.nada.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/** 회차별 알림을 한 번만 보내기 위한 발송 기록 */
@Entity
@Table(name = "notifications",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "draw_no", "channel"}))
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "draw_no", nullable = false)
    private int drawNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    protected Notification() {}

    public Notification(long userId, int drawNo, NotificationChannel channel, Instant sentAt) {
        this.userId = userId;
        this.drawNo = drawNo;
        this.channel = channel;
        this.sentAt = sentAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public int getDrawNo() { return drawNo; }
    public NotificationChannel getChannel() { return channel; }
    public Instant getSentAt() { return sentAt; }
}
