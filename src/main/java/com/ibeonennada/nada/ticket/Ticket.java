package com.ibeonennada.nada.ticket;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.number.LottoGame;
import com.ibeonennada.nada.prize.Prize;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "tickets")
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "draw_no", nullable = false)
    private int drawNo;

    @Column(name = "numbers", nullable = false, length = 17)
    private LottoGame game;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketSource source;

    /** 결과 확인 전이면 null, 낙첨이면 0 */
    @Column(name = "prize_rank")
    private Integer prizeRank;

    @Column(name = "purchased_at")
    private Instant purchasedAt;

    protected Ticket() {}

    public static Ticket manual(long userId, int drawNo, LottoGame game, Instant purchasedAt) {
        Ticket ticket = new Ticket();
        ticket.userId = userId;
        ticket.drawNo = drawNo;
        ticket.game = game;
        ticket.status = TicketStatus.PURCHASED;
        ticket.source = TicketSource.MANUAL;
        ticket.purchasedAt = purchasedAt;
        return ticket;
    }

    public void settle(DrawResult result) {
        if (result.getDrawNo() != drawNo) throw new IllegalArgumentException("다른 회차의 결과입니다.");
        prizeRank = Prize.of(game, result).rank();
    }

    /** 결과 확인 전이면 null */
    public Prize getPrize() { return prizeRank == null ? null : Prize.ofRank(prizeRank); }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public int getDrawNo() { return drawNo; }
    public LottoGame getGame() { return game; }
    public TicketStatus getStatus() { return status; }
    public TicketSource getSource() { return source; }
    public Instant getPurchasedAt() { return purchasedAt; }
}
