package com.ibeonennada.nada.prize;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.number.LottoGame;
import java.util.Arrays;

public enum Prize {
    NONE(0, 0),
    FIRST(1, 0),
    SECOND(2, 0),
    THIRD(3, 0),
    FOURTH(4, 50_000),
    FIFTH(5, 5_000);

    private final int rank;
    private final int fixedAmount;

    Prize(int rank, int fixedAmount) {
        this.rank = rank;
        this.fixedAmount = fixedAmount;
    }

    public static Prize of(LottoGame game, DrawResult result) {
        long matched = game.numbers().stream().filter(result.getGame().numbers()::contains).count();
        return switch ((int) matched) {
            case 6 -> FIRST;
            case 5 -> game.numbers().contains(result.getBonus()) ? SECOND : THIRD;
            case 4 -> FOURTH;
            case 3 -> FIFTH;
            default -> NONE;
        };
    }

    public static Prize ofRank(int rank) {
        return Arrays.stream(values()).filter(prize -> prize.rank == rank).findFirst().orElseThrow();
    }

    /** 낙첨이면 0 */
    public int rank() { return rank; }

    /** 당첨금이 회차마다 달라지는 1~3등과 낙첨은 0 */
    public int fixedAmount() { return fixedAmount; }

    public boolean isWin() { return this != NONE; }

    public String label() { return isWin() ? rank + "등" : "낙첨"; }
}
