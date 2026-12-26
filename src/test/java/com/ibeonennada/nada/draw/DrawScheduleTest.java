package com.ibeonennada.nada.draw;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DrawScheduleTest {
    private static DrawSchedule at(String time) {
        return new DrawSchedule(Clock.fixed(OffsetDateTime.parse(time).toInstant(), ZoneOffset.UTC));
    }

    @ParameterizedTest
    @CsvSource({
            "2026-12-25T23:59:00+09:00, 1256",
            "2026-12-26T20:34:59+09:00, 1256",
            "2026-12-26T20:35:00+09:00, 1257",
            "2026-12-27T00:00:00+09:00, 1257",
            "2027-01-02T08:00:00+09:00, 1257",
    })
    void changesDrawOnSaturdayNightInSeoul(String time, int currentNo) {
        assertThat(at(time).currentNo()).isEqualTo(currentNo);
        assertThat(at(time).latestDrawnNo()).isEqualTo(currentNo - 1);
    }

    /** 1200회와 1255회는 동행복권에서 확인한 날짜다. */
    @Test
    void knowsDrawDates() {
        DrawSchedule schedule = at("2026-12-26T00:00:00+09:00");
        assertThat(schedule.dateOf(1)).isEqualTo(LocalDate.of(2002, 12, 7));
        assertThat(schedule.dateOf(1200)).isEqualTo(LocalDate.of(2025, 11, 29));
        assertThat(schedule.dateOf(1255)).isEqualTo(LocalDate.of(2026, 12, 19));
    }
}
