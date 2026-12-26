package com.ibeonennada.nada.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.draw.DrawResultClient;
import com.ibeonennada.nada.draw.DrawSchedule;
import com.ibeonennada.nada.number.LottoGame;
import com.ibeonennada.nada.prize.Prize;
import com.ibeonennada.nada.user.User;
import com.ibeonennada.nada.user.UserRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser("lotto1")
class TicketControllerTest {
    private static final LottoGame GAME = new LottoGame(List.of(1, 7, 11, 22, 30, 45));

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired TicketRepository tickets;
    @Autowired TicketService service;
    @Autowired DrawSchedule schedule;
    @MockitoBean DrawResultClient client;
    private long userId;

    @BeforeEach
    void setUp() {
        userId = users.save(new User("lotto1", "hash", null)).getId();
    }

    private ResultActions register(int drawNo, String... numbers) throws Exception {
        return mvc.perform(post("/tickets").param("drawNo", String.valueOf(drawNo))
                .param("numbers", numbers).with(csrf())).andExpect(redirectedUrl("/tickets"));
    }

    @Test
    void registersSortedNumbers() throws Exception {
        register(schedule.currentNo(), "45", "1", "30", "7", "22", "11");
        assertThat(service.recentTickets(userId)).singleElement().satisfies(ticket -> {
            assertThat(ticket.getGame()).isEqualTo(GAME);
            assertThat(ticket.getStatus()).isEqualTo(TicketStatus.PURCHASED);
            assertThat(ticket.getPrize()).isNull();
        });
        mvc.perform(get("/tickets")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1,1,2,3,4,5", "1,2,3,4,5,46", "1,2,3,4,5,", "0,1,2,3,4,5"})
    void rejectsInvalidNumbers(String numbers) throws Exception {
        register(schedule.currentNo(), numbers.split(",", -1))
                .andExpect(flash().attribute("error", "1부터 45까지 서로 다른 숫자 6개를 입력해 주세요."));
        assertThat(tickets.count()).isZero();
    }

    @Test
    void rejectsDrawOutOfRange() throws Exception {
        for (int drawNo : new int[] {schedule.currentNo() + 1, schedule.currentNo() - 5}) {
            register(drawNo, "1", "2", "3", "4", "5", "6").andExpect(flash().attribute("error", "등록할 수 없는 회차예요."));
        }
        assertThat(tickets.count()).isZero();
    }

    @Test
    void settlesPastDrawImmediately() throws Exception {
        int drawNo = schedule.latestDrawnNo();
        when(client.fetch(drawNo)).thenReturn(Optional.of(new DrawResult(drawNo,
                new LottoGame(List.of(1, 7, 11, 40, 41, 42)), 45, LocalDate.of(2026, 12, 19))));
        register(drawNo, "1", "7", "11", "22", "30", "45");
        assertThat(service.recentTickets(userId)).singleElement()
                .extracting(Ticket::getPrize).isEqualTo(Prize.FIFTH);
    }

    @Test
    void keepsPastTicketWhenResultIsUnavailable() throws Exception {
        when(client.fetch(schedule.latestDrawnNo())).thenThrow(new IllegalStateException("점검 중"));
        register(schedule.latestDrawnNo(), "1", "7", "11", "22", "30", "45");
        assertThat(service.recentTickets(userId)).singleElement().extracting(Ticket::getPrize).isNull();
    }

    @Test
    void deletesOnlyOwnTickets() throws Exception {
        long otherId = users.save(new User("lotto2", "hash", null)).getId();
        service.registerManual(userId, schedule.currentNo(), List.of(GAME));
        service.registerManual(otherId, schedule.currentNo(), List.of(GAME));

        for (Ticket ticket : tickets.findAll()) {
            mvc.perform(post("/tickets/" + ticket.getId() + "/delete").with(csrf()));
        }
        assertThat(service.recentTickets(userId)).isEmpty();
        assertThat(service.recentTickets(otherId)).hasSize(1);
    }

    @Test
    void registersPickedGamesOnlyOnce() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/numbers").param("count", "3").session(session).with(csrf()));
        String drawNo = String.valueOf(schedule.currentNo());
        mvc.perform(post("/numbers/purchased").param("drawNo", drawNo).param("games", "0", "2")
                .session(session).with(csrf())).andExpect(redirectedUrl("/tickets"));
        // 같은 요청이 다시 와도 이미 등록한 번호는 목록에 없다
        mvc.perform(post("/numbers/purchased").param("drawNo", drawNo).param("games", "0", "2")
                .session(session).with(csrf())).andExpect(redirectedUrl("/"));
        assertThat(service.recentTickets(userId)).hasSize(2);
    }
}
