package com.ibeonennada.nada.ticket;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findByUserIdAndStatusAndDrawNoGreaterThanEqualOrderByDrawNoDescIdAsc(
            long userId, TicketStatus status, int drawNo);

    List<Ticket> findByUserIdAndStatusOrderByDrawNoDescIdAsc(long userId, TicketStatus status);

    List<Ticket> findByDrawNoAndStatusAndPrizeRankIsNull(int drawNo, TicketStatus status);

    List<Ticket> findByDrawNoAndPrizeRankIsNotNullOrderById(int drawNo);

    @Query("select distinct t.drawNo from Ticket t "
            + "where t.prizeRank is null and t.status = :status and t.drawNo <= :latestDrawNo")
    List<Integer> findUnsettledDrawNos(TicketStatus status, int latestDrawNo);

    @Transactional
    long deleteByIdAndUserIdAndSource(long id, long userId, TicketSource source);
}
