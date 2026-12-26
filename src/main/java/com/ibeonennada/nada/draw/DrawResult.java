package com.ibeonennada.nada.draw;

import com.ibeonennada.nada.number.LottoGame;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "draw_results")
public class DrawResult {
    @Id
    @Column(name = "draw_no")
    private Integer drawNo;

    @Column(name = "numbers", nullable = false, length = 17)
    private LottoGame game;

    @Column(nullable = false)
    private int bonus;

    @Column(name = "drawn_at", nullable = false)
    private LocalDate drawnAt;

    protected DrawResult() {}

    public DrawResult(int drawNo, LottoGame game, int bonus, LocalDate drawnAt) {
        if (bonus < 1 || bonus > LottoGame.MAX_NUMBER || game.numbers().contains(bonus)) {
            throw new IllegalArgumentException("보너스 번호가 올바르지 않습니다.");
        }
        this.drawNo = drawNo;
        this.game = game;
        this.bonus = bonus;
        this.drawnAt = drawnAt;
    }

    public Integer getDrawNo() { return drawNo; }
    public LottoGame getGame() { return game; }
    public int getBonus() { return bonus; }
    public LocalDate getDrawnAt() { return drawnAt; }
}
