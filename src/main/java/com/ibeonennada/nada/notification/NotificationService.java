package com.ibeonennada.nada.notification;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.ticket.Ticket;
import com.ibeonennada.nada.ticket.TicketRepository;
import com.ibeonennada.nada.user.User;
import com.ibeonennada.nada.user.UserRepository;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final TicketRepository tickets;
    private final UserRepository users;
    private final NotificationRepository notifications;
    private final List<NotificationSender> senders;
    private final Clock clock;

    public NotificationService(TicketRepository tickets, UserRepository users, NotificationRepository notifications,
                               List<NotificationSender> senders, Clock clock) {
        this.tickets = tickets;
        this.users = users;
        this.notifications = notifications;
        this.senders = senders;
        this.clock = clock;
    }

    /** 이 회차 번호를 산 사용자에게 결과를 알린다. 여러 번 불러도 이미 보낸 알림은 다시 보내지 않는다. */
    public void notifyResult(DrawResult result) {
        Map<Long, List<Ticket>> byUser = tickets.findByDrawNoAndPrizeRankIsNotNullOrderById(result.getDrawNo())
                .stream().collect(Collectors.groupingBy(Ticket::getUserId));
        for (User user : users.findAllById(byUser.keySet())) {
            DrawMessage message = DrawMessage.of(result, byUser.get(user.getId()));
            for (NotificationSender sender : senders) {
                if (sender.canSend(user)) sendOnce(sender, user, result.getDrawNo(), message);
            }
        }
    }

    /** 보내기 전에 먼저 기록해 두 번 보내지 않게 하고, 실패가 확인되면 기록을 지워 다음에 다시 보낸다. */
    private void sendOnce(NotificationSender sender, User user, int drawNo, DrawMessage message) {
        if (notifications.existsByUserIdAndDrawNoAndChannel(user.getId(), drawNo, sender.channel())) return;
        Notification claimed;
        try {
            claimed = notifications.saveAndFlush(
                    new Notification(user.getId(), drawNo, sender.channel(), clock.instant()));
        } catch (DataIntegrityViolationException alreadyClaimed) {
            return;
        }
        try {
            sender.send(user, message);
        } catch (RuntimeException exception) {
            notifications.delete(claimed);
            log.warn("{}회 {} 알림을 보내지 못했습니다. 사용자 {}: {}",
                    drawNo, sender.channel(), user.getId(), exception.toString());
        }
    }
}
