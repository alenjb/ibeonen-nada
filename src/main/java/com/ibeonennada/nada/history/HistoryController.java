package com.ibeonennada.nada.history;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.draw.DrawResultRepository;
import com.ibeonennada.nada.draw.DrawSchedule;
import com.ibeonennada.nada.ticket.Ticket;
import com.ibeonennada.nada.ticket.TicketRepository;
import com.ibeonennada.nada.ticket.TicketStatus;
import com.ibeonennada.nada.user.UserRepository;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HistoryController {
    private final TicketRepository tickets;
    private final DrawResultRepository results;
    private final DrawSchedule schedule;
    private final UserRepository users;

    public HistoryController(TicketRepository tickets, DrawResultRepository results, DrawSchedule schedule,
                             UserRepository users) {
        this.tickets = tickets;
        this.results = results;
        this.schedule = schedule;
        this.users = users;
    }

    @GetMapping("/history")
    public String history(Principal principal, Model model) {
        TreeMap<Integer, List<Ticket>> byDraw = tickets
                .findByUserIdAndStatusOrderByDrawNoDescIdAsc(
                        users.getCurrent(principal).getId(), TicketStatus.PURCHASED)
                .stream().collect(Collectors.groupingBy(Ticket::getDrawNo, TreeMap::new, Collectors.toList()));
        Map<Integer, DrawResult> resultByDraw = results.findAllById(byDraw.keySet()).stream()
                .collect(Collectors.toMap(DrawResult::getDrawNo, Function.identity()));

        int currentNo = schedule.currentNo();
        List<DrawHistory> past = byDraw.headMap(currentNo, false).descendingMap().entrySet().stream()
                .map(entry -> toHistory(entry.getKey(), resultByDraw.get(entry.getKey()), entry.getValue())).toList();
        DrawHistory latest = results.findFirstByOrderByDrawNoDesc()
                .map(result -> toHistory(result.getDrawNo(), result,
                        byDraw.getOrDefault(result.getDrawNo(), List.of())))
                .orElse(null);

        model.addAttribute("latest", latest);
        model.addAttribute("past", past);
        model.addAttribute("current", toHistory(currentNo, null, byDraw.getOrDefault(currentNo, List.of())));
        return "history";
    }

    private DrawHistory toHistory(int drawNo, DrawResult result, List<Ticket> drawTickets) {
        return new DrawHistory(drawNo, schedule.dateOf(drawNo), result, drawTickets);
    }
}
