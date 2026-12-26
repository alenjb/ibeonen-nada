package com.ibeonennada.nada.ticket;

import com.ibeonennada.nada.draw.DrawSchedule;
import com.ibeonennada.nada.number.LottoGame;
import com.ibeonennada.nada.user.UserRepository;
import java.security.Principal;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class TicketController {
    private final TicketService tickets;
    private final DrawSchedule schedule;
    private final UserRepository users;

    public TicketController(TicketService tickets, DrawSchedule schedule, UserRepository users) {
        this.tickets = tickets;
        this.schedule = schedule;
        this.users = users;
    }

    @GetMapping("/tickets")
    public String tickets(Principal principal, Model model) {
        model.addAttribute("draws", tickets.selectableDraws());
        model.addAttribute("schedule", schedule);
        model.addAttribute("tickets", tickets.recentTickets(users.getCurrent(principal).getId()));
        return "tickets";
    }

    @PostMapping("/tickets")
    public String register(@RequestParam int drawNo, @RequestParam(required = false) List<Integer> numbers,
                           Principal principal, RedirectAttributes redirect) {
        try {
            tickets.registerManual(users.getCurrent(principal).getId(), drawNo, List.of(toGame(numbers)));
            redirect.addFlashAttribute("notice", drawNo + "회 번호를 등록했어요.");
        } catch (TicketException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
            redirect.addFlashAttribute("enteredNumbers", numbers);
        }
        redirect.addFlashAttribute("enteredDrawNo", drawNo);
        return "redirect:/tickets";
    }

    @PostMapping("/tickets/{id}/delete")
    public String delete(@PathVariable long id, Principal principal, RedirectAttributes redirect) {
        tickets.deleteManual(users.getCurrent(principal).getId(), id);
        redirect.addFlashAttribute("notice", "번호를 지웠어요.");
        return "redirect:/tickets";
    }

    private static LottoGame toGame(List<Integer> numbers) {
        try {
            return new LottoGame(numbers == null ? List.of() : numbers.stream().filter(Objects::nonNull).toList());
        } catch (IllegalArgumentException exception) {
            throw new TicketException("1부터 45까지 서로 다른 숫자 6개를 입력해 주세요.");
        }
    }
}
