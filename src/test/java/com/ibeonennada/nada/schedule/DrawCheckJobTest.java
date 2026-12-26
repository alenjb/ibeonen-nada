package com.ibeonennada.nada.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.draw.DrawResultClient;
import com.ibeonennada.nada.draw.DrawSchedule;
import com.ibeonennada.nada.number.LottoGame;
import com.ibeonennada.nada.prize.Prize;
import com.ibeonennada.nada.ticket.Ticket;
import com.ibeonennada.nada.ticket.TicketRepository;
import com.ibeonennada.nada.user.User;
import com.ibeonennada.nada.user.UserRepository;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {"MAIL_HOST=smtp.example.com", "MAIL_FROM=nada@example.com"})
@Transactional
class DrawCheckJobTest {
    private static final LottoGame WINNING = new LottoGame(List.of(1, 2, 3, 4, 5, 6));

    @Autowired DrawCheckJob job;
    @Autowired DrawSchedule schedule;
    @Autowired UserRepository users;
    @Autowired TicketRepository tickets;
    @MockitoBean DrawResultClient client;
    @MockitoBean JavaMailSender mailSender;
    private long userId;
    private int latest;

    @BeforeEach
    void setUp() {
        userId = users.save(new User("lotto1", "hash", "a@example.com")).getId();
        latest = schedule.latestDrawnNo();
    }

    private Ticket buy(int drawNo) {
        return tickets.save(Ticket.manual(userId, drawNo, WINNING, Instant.now()));
    }

    private Optional<DrawResult> resultOf(int drawNo) {
        return Optional.of(new DrawResult(drawNo, WINNING, 7, schedule.dateOf(drawNo)));
    }

    @Test
    void retriesUntilResultIsPublishedThenNotifiesOnce() {
        Ticket ticket = buy(latest);
        when(client.fetch(latest)).thenReturn(Optional.empty()).thenReturn(resultOf(latest));

        job.run();
        assertThat(ticket.getPrize()).isNull();
        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        job.run();
        job.run();
        assertThat(ticket.getPrize()).isEqualTo(Prize.FIRST);
        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
        verify(client, times(2)).fetch(latest);
    }

    @Test
    void settlesOlderDrawsWithoutNotifyingAndLeavesFutureDraws() {
        Ticket older = buy(latest - 2);
        Ticket future = buy(latest + 1);
        when(client.fetch(anyInt())).thenAnswer(call -> resultOf(call.getArgument(0)));

        job.run();
        assertThat(older.getPrize()).isEqualTo(Prize.FIRST);
        assertThat(future.getPrize()).isNull();
        verify(client, never()).fetch(latest + 1);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    /** 테스트에서는 스케줄을 끄므로 운영 설정 파일의 값을 직접 확인한다. */
    @Test
    void startsSaturdayAt2105AndRepeatsEveryFiveMinutes() throws IOException {
        Properties properties = PropertiesLoaderUtils.loadProperties(
                new FileSystemResource("src/main/resources/application.properties"));
        CronExpression cron = CronExpression.parse(properties.getProperty("app.draw-check.cron"));
        LocalDateTime first = cron.next(LocalDateTime.of(2026, 12, 25, 12, 0));
        assertThat(first).isEqualTo("2026-12-26T21:05:00");
        assertThat(cron.next(first)).isEqualTo("2026-12-26T21:10:00");
        CronExpression fallback = CronExpression.parse(properties.getProperty("app.draw-check.fallback-cron"));
        assertThat(fallback.next(first)).isEqualTo("2026-12-27T09:05:00");
    }
}
