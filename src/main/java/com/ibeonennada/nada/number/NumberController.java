package com.ibeonennada.nada.number;

import com.ibeonennada.nada.draw.DrawSchedule;
import com.ibeonennada.nada.ticket.TicketException;
import com.ibeonennada.nada.ticket.TicketService;
import com.ibeonennada.nada.user.UserRepository;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class NumberController {
    private static final String GAMES = "games";
    private static final int DEFAULT_COUNT = 5;

    private final LottoNumberGenerator generator;
    private final TicketService tickets;
    private final DrawSchedule schedule;
    private final UserRepository users;

    public NumberController(LottoNumberGenerator generator, TicketService tickets, DrawSchedule schedule,
                            UserRepository users) {
        this.generator = generator;
        this.tickets = tickets;
        this.schedule = schedule;
        this.users = users;
    }

    /** 새로고침하거나 다른 화면에 다녀와도 유지되도록 뽑은 번호를 세션에 둔다. */
    @GetMapping("/")
    public String numbers(HttpSession session, Model model) {
        List<LottoGame> games = drawnGames(session);
        model.addAttribute(GAMES, games);
        model.addAttribute("count", games.isEmpty() ? DEFAULT_COUNT : games.size());
        model.addAttribute("maxGames", LottoNumberGenerator.MAX_GAMES);
        model.addAttribute("drawNo", schedule.currentNo());
        return "numbers";
    }

    @PostMapping("/numbers")
    public String draw(@RequestParam int count, HttpSession session, RedirectAttributes redirect) {
        if (count < 1 || count > LottoNumberGenerator.MAX_GAMES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        session.setAttribute(GAMES, generator.generate(count));
        redirect.addFlashAttribute("drawn", true);
        return "redirect:/";
    }

    /** 뽑은 번호 중 사용자가 직접 산 것을 이번 회차로 등록한다. */
    @PostMapping("/numbers/purchased")
    public String registerPurchased(@RequestParam int drawNo, @RequestParam(defaultValue = "") List<Integer> games,
                                    Principal principal, HttpSession session, RedirectAttributes redirect) {
        List<LottoGame> remaining = new ArrayList<>(drawnGames(session));
        if (games.stream().anyMatch(index -> index < 0 || index >= remaining.size())) {
            redirect.addFlashAttribute("error", "번호가 바뀌었어요. 다시 골라 주세요.");
            return "redirect:/";
        }
        List<LottoGame> purchased = games.stream().distinct().map(remaining::get).toList();
        try {
            tickets.registerManual(users.getCurrent(principal).getId(), drawNo, purchased);
        } catch (TicketException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            return "redirect:/";
        }
        // 같은 번호를 두 번 등록하지 않도록 등록한 번호는 목록에서 뺀다
        purchased.forEach(remaining::remove);
        session.setAttribute(GAMES, List.copyOf(remaining));
        redirect.addFlashAttribute("notice", drawNo + "회 번호 " + purchased.size() + "게임을 등록했어요.");
        return "redirect:/tickets";
    }

    @SuppressWarnings("unchecked")
    private static List<LottoGame> drawnGames(HttpSession session) {
        Object games = session.getAttribute(GAMES);
        return games == null ? List.of() : (List<LottoGame>) games;
    }
}
