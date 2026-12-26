package com.ibeonennada.nada.draw;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import org.springframework.stereotype.Component;

/** 매주 토요일 추첨을 기준으로 회차를 계산한다. */
@Component
public class DrawSchedule {
    public static final String ZONE = "Asia/Seoul";
    private static final LocalDate FIRST_DRAW = LocalDate.of(2002, 12, 7);
    private static final LocalTime DRAW_TIME = LocalTime.of(20, 35);

    private final Clock clock;

    public DrawSchedule(Clock clock) {
        this.clock = clock;
    }

    /** 가장 최근에 추첨한 회차. 결과가 아직 공개되지 않았을 수 있다. */
    public int latestDrawnNo() {
        ZonedDateTime now = clock.instant().atZone(ZoneId.of(ZONE));
        LocalDate saturday = now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY));
        if (saturday.equals(now.toLocalDate()) && now.toLocalTime().isBefore(DRAW_TIME)) {
            saturday = saturday.minusWeeks(1);
        }
        return (int) ChronoUnit.WEEKS.between(FIRST_DRAW, saturday) + 1;
    }

    /** 다음에 추첨할 회차 */
    public int currentNo() {
        return latestDrawnNo() + 1;
    }

    public LocalDate dateOf(int drawNo) {
        return FIRST_DRAW.plusWeeks(drawNo - 1L);
    }
}
