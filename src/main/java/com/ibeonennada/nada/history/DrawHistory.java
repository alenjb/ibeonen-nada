package com.ibeonennada.nada.history;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.prize.Prize;
import com.ibeonennada.nada.prize.PrizeSummary;
import com.ibeonennada.nada.ticket.Ticket;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** 한 회차에 내가 산 번호와 결과. 결과가 아직 없으면 {@code result}는 null이다. */
public record DrawHistory(int drawNo, LocalDate drawnAt, DrawResult result, List<Ticket> tickets) {
    public PrizeSummary summary() {
        return new PrizeSummary(tickets.stream().map(Ticket::getPrize).filter(Objects::nonNull).toList());
    }

    /** 색을 칠해 보여줄 맞힌 번호. 보너스 번호는 2등일 때만 의미가 있다. */
    public List<Integer> hits(Ticket ticket) {
        if (result == null) return null;
        List<Integer> winning = result.getGame().numbers();
        return ticket.getPrize() == Prize.SECOND
                ? Stream.concat(winning.stream(), Stream.of(result.getBonus())).toList()
                : winning;
    }
}
