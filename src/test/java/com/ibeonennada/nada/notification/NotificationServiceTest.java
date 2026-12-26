package com.ibeonennada.nada.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.number.LottoGame;
import com.ibeonennada.nada.ticket.Ticket;
import com.ibeonennada.nada.ticket.TicketRepository;
import com.ibeonennada.nada.user.User;
import com.ibeonennada.nada.user.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {"MAIL_HOST=smtp.example.com", "MAIL_FROM=nada@example.com"})
@Transactional
class NotificationServiceTest {
    private static final DrawResult RESULT =
            new DrawResult(1255, new LottoGame(List.of(4, 14, 16, 23, 31, 45)), 27, LocalDate.of(2026, 12, 19));

    @Autowired NotificationService service;
    @Autowired NotificationRepository notifications;
    @Autowired UserRepository users;
    @Autowired TicketRepository tickets;
    @MockitoBean JavaMailSender mailSender;

    private long userWithTicket(String loginId, String email, Integer... numbers) {
        long userId = users.save(new User(loginId, "hash", email)).getId();
        Ticket ticket = Ticket.manual(userId, 1255, new LottoGame(List.of(numbers)), Instant.now());
        ticket.settle(RESULT);
        tickets.save(ticket);
        return userId;
    }

    @Test
    void sendsOnlyOncePerDraw() {
        userWithTicket("lotto1", "a@example.com", 4, 14, 16, 1, 2, 3);
        service.notifyResult(RESULT);
        service.notifyResult(RESULT);

        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(mail.capture());
        assertThat(mail.getValue().getTo()).containsExactly("a@example.com");
        assertThat(mail.getValue().getFrom()).isEqualTo("nada@example.com");
        assertThat(mail.getValue().getSubject()).isEqualTo("[이번엔 나다] 1255회 5등 당첨!");
        assertThat(mail.getValue().getText()).contains("1게임 중 5등 1게임 당첨 (5,000원)",
                "4, 14, 16, 23, 31, 45 + 보너스 27", "1, 2, 3, 4, 14, 16  5등");
    }

    @Test
    void retriesAfterFailureWithoutAffectingOthers() {
        userWithTicket("lotto1", "a@example.com", 1, 2, 3, 5, 6, 7);
        userWithTicket("lotto2", "b@example.com", 1, 2, 3, 5, 6, 7);
        doThrow(new MailSendException("실패")).doNothing().when(mailSender).send(any(SimpleMailMessage.class));

        service.notifyResult(RESULT);
        assertThat(notifications.count()).isEqualTo(1);
        service.notifyResult(RESULT);
        assertThat(notifications.count()).isEqualTo(2);
        verify(mailSender, times(3)).send(any(SimpleMailMessage.class));
    }

    @Test
    void skipsUsersWithoutEmailOrTickets() {
        userWithTicket("lotto1", null, 1, 2, 3, 5, 6, 7);
        users.save(new User("lotto2", "hash", "b@example.com"));
        service.notifyResult(RESULT);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        assertThat(notifications.count()).isZero();
    }
}
