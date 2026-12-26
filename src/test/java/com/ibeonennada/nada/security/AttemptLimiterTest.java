package com.ibeonennada.nada.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AttemptLimiterTest {
    private final MutableClock clock = new MutableClock();
    private final AttemptLimiter limiter = new AttemptLimiter(clock);

    private void useAllAttempts(String key) {
        for (int i = 0; i < AttemptLimiter.MAX_ATTEMPTS; i++) assertThat(limiter.tryAcquire(key)).isTrue();
    }

    @Test
    void blocksOnlyTheKeyThatUsedAllAttempts() {
        useAllAttempts("a");
        assertThat(limiter.tryAcquire("a")).isFalse();
        assertThat(limiter.tryAcquire("b")).isTrue();
    }

    @Test
    void allowsAgainAfterWindow() {
        useAllAttempts("a");
        clock.advance(AttemptLimiter.WINDOW.minusSeconds(1));
        assertThat(limiter.tryAcquire("a")).isFalse();
        clock.advance(java.time.Duration.ofSeconds(1));
        assertThat(limiter.tryAcquire("a")).isTrue();
    }

    @Test
    void resetClearsAttempts() {
        useAllAttempts("a");
        limiter.reset("a");
        assertThat(limiter.tryAcquire("a")).isTrue();
    }
}
