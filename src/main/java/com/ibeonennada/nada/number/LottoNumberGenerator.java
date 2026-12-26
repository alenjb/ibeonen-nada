package com.ibeonennada.nada.number;

import java.security.SecureRandom;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class LottoNumberGenerator {
    public static final int MAX_GAMES = 10;

    private final SecureRandom random = new SecureRandom();

    public List<LottoGame> generate(int count) {
        if (count < 1 || count > MAX_GAMES) throw new IllegalArgumentException("1~10게임만 뽑을 수 있습니다.");
        return Stream.generate(this::generateOne).limit(count).toList();
    }

    private LottoGame generateOne() {
        return new LottoGame(random.ints(1, LottoGame.MAX_NUMBER + 1)
                .distinct().limit(LottoGame.SIZE).boxed().toList());
    }
}
