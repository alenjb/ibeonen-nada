package com.ibeonennada.nada.ticket;

import com.ibeonennada.nada.draw.DrawSchedule;
import com.ibeonennada.nada.number.LottoGame;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;

@Service
public class TicketService {
    /** 이번 회차와 지난 4개 회차까지 등록할 수 있다. */
    private static final int PAST_DRAWS = 4;

    private final TicketRepository tickets;
    private final DrawSchedule schedule;
    private final Clock clock;

    public TicketService(TicketRepository tickets, DrawSchedule schedule, Clock clock) {
        this.tickets = tickets;
        this.schedule = schedule;
        this.clock = clock;
    }

    /** 등록할 수 있는 회차를 최신순으로 돌려준다. */
    public List<Integer> selectableDraws() {
        int current = schedule.currentNo();
        return IntStream.rangeClosed(0, PAST_DRAWS).mapToObj(ago -> current - ago).toList();
    }

    /** 사용자가 동행복권이나 판매점에서 직접 산 번호를 등록한다. */
    public void registerManual(long userId, int drawNo, List<LottoGame> games) {
        if (games.isEmpty()) throw new TicketException("등록할 번호를 골라 주세요.");
        if (!selectableDraws().contains(drawNo)) throw new TicketException("등록할 수 없는 회차예요.");
        Instant now = clock.instant();
        tickets.saveAll(games.stream().map(game -> Ticket.manual(userId, drawNo, game, now)).toList());
    }

    /** 등록할 수 있는 회차에 이미 등록한 번호 */
    public List<Ticket> recentTickets(long userId) {
        return tickets.findByUserIdAndStatusAndDrawNoGreaterThanEqualOrderByDrawNoDescIdAsc(
                userId, TicketStatus.PURCHASED, selectableDraws().getLast());
    }

    /** 직접 등록한 본인 번호만 지운다. */
    public void deleteManual(long userId, long ticketId) {
        tickets.deleteByIdAndUserIdAndSource(ticketId, userId, TicketSource.MANUAL);
    }
}
