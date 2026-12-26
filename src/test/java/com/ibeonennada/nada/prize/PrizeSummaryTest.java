package com.ibeonennada.nada.prize;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PrizeSummaryTest {
    @Test
    void sumsFixedPrizes() {
        PrizeSummary summary = new PrizeSummary(List.of(Prize.FIFTH, Prize.NONE, Prize.FOURTH, Prize.FIFTH));
        assertThat(summary.best()).isEqualTo(Prize.FOURTH);
        assertThat(summary.fixedAmount()).isEqualTo(60_000);
        assertThat(summary.winCounts()).isEqualTo("4등 1게임, 5등 2게임");
    }

    @Test
    void doesNotGuessAmountOfHigherPrizes() {
        PrizeSummary summary = new PrizeSummary(List.of(Prize.FIFTH, Prize.SECOND));
        assertThat(summary.best()).isEqualTo(Prize.SECOND);
        assertThat(summary.fixedAmount()).isZero();
    }

    @Test
    void handlesNoWin() {
        PrizeSummary summary = new PrizeSummary(List.of(Prize.NONE));
        assertThat(summary.best()).isEqualTo(Prize.NONE);
        assertThat(summary.winCounts()).isEmpty();
    }
}
