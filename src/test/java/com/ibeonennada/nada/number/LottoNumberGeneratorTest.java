package com.ibeonennada.nada.number;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LottoNumberGeneratorTest {
    private final LottoNumberGenerator generator = new LottoNumberGenerator();

    @ParameterizedTest
    @ValueSource(ints = {1, 5, 10})
    void generatesRequestedNumberOfGames(int count) {
        assertThat(generator.generate(count)).hasSize(count);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 11})
    void rejectsCountOutOfRange(int count) {
        assertThatThrownBy(() -> generator.generate(count)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void everyGameIsSortedUniqueAndCoversAllNumbers() {
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            for (LottoGame game : generator.generate(10)) {
                assertThat(game.numbers()).hasSize(6).doesNotHaveDuplicates().isSorted()
                        .allMatch(number -> number >= 1 && number <= 45);
                seen.addAll(game.numbers());
            }
        }
        assertThat(seen).hasSize(45);
    }

    @Test
    void gameSortsAndValidatesNumbers() {
        assertThat(new LottoGame(List.of(45, 1, 30, 7, 22, 11)).numbers()).containsExactly(1, 7, 11, 22, 30, 45);
        assertThatThrownBy(() -> new LottoGame(List.of(1, 1, 2, 3, 4, 5))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LottoGame(List.of(1, 2, 3, 4, 5, 46))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LottoGame(List.of(1, 2, 3, 4, 5))).isInstanceOf(IllegalArgumentException.class);
    }
}
