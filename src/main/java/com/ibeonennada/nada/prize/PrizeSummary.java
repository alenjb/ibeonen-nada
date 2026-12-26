package com.ibeonennada.nada.prize;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 한 회차에 산 여러 게임의 당첨 결과 요약 */
public record PrizeSummary(List<Prize> prizes) {
    /** 가장 높은 등수. 모두 낙첨이면 {@link Prize#NONE} */
    public Prize best() {
        return wins().min(Comparator.comparingInt(Prize::rank)).orElse(Prize.NONE);
    }

    /** 당첨금 합계. 금액이 회차마다 다른 1~3등이 섞여 있으면 알 수 없으므로 0 */
    public int fixedAmount() {
        boolean known = wins().allMatch(prize -> prize.fixedAmount() > 0);
        return known ? wins().mapToInt(Prize::fixedAmount).sum() : 0;
    }

    /** 예: "4등 1게임, 5등 2게임". 모두 낙첨이면 빈 문자열 */
    public String winCounts() {
        return Stream.of(Prize.values()).filter(Prize::isWin)
                .filter(prizes::contains)
                .map(prize -> prize.label() + " " + prizes.stream().filter(prize::equals).count() + "게임")
                .collect(Collectors.joining(", "));
    }

    private Stream<Prize> wins() {
        return prizes.stream().filter(Prize::isWin);
    }
}
