package com.ibeonennada.nada.number;

import java.util.List;

/** 로또 6/45 한 게임. 1~45 중 서로 다른 숫자 6개를 오름차순으로 담는다. */
public record LottoGame(List<Integer> numbers) {
    public static final int SIZE = 6;
    public static final int MAX_NUMBER = 45;

    public LottoGame {
        numbers = numbers.stream().sorted().toList();
        if (numbers.size() != SIZE || numbers.stream().distinct().count() != SIZE
                || numbers.getFirst() < 1 || numbers.getLast() > MAX_NUMBER) {
            throw new IllegalArgumentException("1~45 중 서로 다른 숫자 6개여야 합니다.");
        }
    }
}
