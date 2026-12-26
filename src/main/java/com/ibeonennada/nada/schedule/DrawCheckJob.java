package com.ibeonennada.nada.schedule;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.draw.DrawResultService;
import com.ibeonennada.nada.draw.DrawSchedule;
import com.ibeonennada.nada.notification.NotificationService;
import com.ibeonennada.nada.ticket.TicketRepository;
import com.ibeonennada.nada.ticket.TicketService;
import com.ibeonennada.nada.ticket.TicketStatus;
import java.util.Optional;
import java.util.TreeSet;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 추첨 결과를 가져와 등수를 계산하고 알린다. 여러 번 실행해도 이미 끝난 일은 다시 하지 않는다. */
@Component
public class DrawCheckJob {
    private final DrawSchedule schedule;
    private final DrawResultService results;
    private final TicketRepository ticketRepository;
    private final TicketService tickets;
    private final NotificationService notifications;

    public DrawCheckJob(DrawSchedule schedule, DrawResultService results, TicketRepository ticketRepository,
                        TicketService tickets, NotificationService notifications) {
        this.schedule = schedule;
        this.results = results;
        this.ticketRepository = ticketRepository;
        this.tickets = tickets;
        this.notifications = notifications;
    }

    @Scheduled(cron = "${app.draw-check.cron}", zone = DrawSchedule.ZONE)
    @Scheduled(cron = "${app.draw-check.fallback-cron}", zone = DrawSchedule.ZONE)
    public void run() {
        int latest = schedule.latestDrawnNo();
        TreeSet<Integer> draws = new TreeSet<>(ticketRepository.findUnsettledDrawNos(TicketStatus.PURCHASED, latest));
        draws.add(latest);
        for (int drawNo : draws) {
            Optional<DrawResult> result = results.collect(drawNo);
            result.ifPresent(tickets::settle);
            // 늦게 등록한 지난 회차는 내역에서만 보여주고 알리지 않는다
            if (drawNo == latest) result.ifPresent(notifications::notifyResult);
        }
    }
}
