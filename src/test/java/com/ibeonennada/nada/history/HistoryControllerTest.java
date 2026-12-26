package com.ibeonennada.nada.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.draw.DrawResultRepository;
import com.ibeonennada.nada.draw.DrawSchedule;
import com.ibeonennada.nada.number.LottoGame;
import com.ibeonennada.nada.ticket.Ticket;
import com.ibeonennada.nada.ticket.TicketService;
import com.ibeonennada.nada.user.User;
import com.ibeonennada.nada.user.UserRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser("lotto1")
class HistoryControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired DrawResultRepository results;
    @Autowired TicketService tickets;
    @Autowired DrawSchedule schedule;
    private long userId;

    @BeforeEach
    void setUp() {
        userId = users.save(new User("lotto1", "hash", null)).getId();
    }

    @Test
    void showsEmptyHistory() throws Exception {
        mvc.perform(get("/history")).andExpect(status().isOk())
                .andExpect(content().string(containsString("아직 확인한 결과가 없어요")));
    }

    @Test
    void showsWinningTicketsOfLatestDraw() throws Exception {
        int drawNo = schedule.latestDrawnNo();
        results.saveAndFlush(new DrawResult(drawNo, new LottoGame(List.of(4, 13, 22, 26, 37, 43)), 40,
                schedule.dateOf(drawNo)));
        tickets.registerManual(userId, drawNo, List.of(
                new LottoGame(List.of(4, 13, 18, 26, 31, 45)), new LottoGame(List.of(2, 10, 21, 29, 35, 41))));
        tickets.registerManual(userId, schedule.currentNo(), List.of(new LottoGame(List.of(1, 2, 3, 4, 5, 6))));

        String html = mvc.perform(get("/history")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("5등 당첨!", "5,000원", ">낙첨<", "이번 " + schedule.currentNo() + "회 1게임");
    }

    @Test
    void highlightsBonusOnlyForSecondPrize() {
        DrawResult result = new DrawResult(1, new LottoGame(List.of(1, 2, 3, 4, 5, 6)), 7, schedule.dateOf(1));
        var second = Ticket.manual(1, 1, new LottoGame(List.of(1, 2, 3, 4, 5, 7)), null);
        var fifth = Ticket.manual(1, 1, new LottoGame(List.of(1, 2, 3, 7, 8, 9)), null);
        second.settle(result);
        fifth.settle(result);
        DrawHistory history = new DrawHistory(1, schedule.dateOf(1), result, List.of(second, fifth));
        assertThat(history.hits(second)).contains(7);
        assertThat(history.hits(fifth)).doesNotContain(7);
    }
}
