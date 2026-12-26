package com.ibeonennada.nada.prize;

import static org.assertj.core.api.Assertions.assertThat;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.number.LottoGame;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PrizeTest {
    private static final DrawResult RESULT =
            new DrawResult(1, new LottoGame(List.of(1, 2, 3, 4, 5, 6)), 7, LocalDate.of(2002, 12, 7));

    @ParameterizedTest
    @CsvSource({
            "1 2 3 4 5 6, FIRST",
            "1 2 3 4 5 7, SECOND",
            "1 2 3 4 5 8, THIRD",
            "1 2 3 4 7 8, FOURTH",
            "1 2 3 4 8 9, FOURTH",
            "1 2 3 7 8 9, FIFTH",
            "1 2 3 8 9 10, FIFTH",
            "1 2 7 8 9 10, NONE",
            "8 9 10 11 12 13, NONE",
    })
    void decidesRank(String numbers, Prize expected) {
        LottoGame game = new LottoGame(Arrays.stream(numbers.split(" ")).map(Integer::valueOf).toList());
        assertThat(Prize.of(game, RESULT)).isEqualTo(expected);
        assertThat(Prize.ofRank(expected.rank())).isEqualTo(expected);
    }
}
