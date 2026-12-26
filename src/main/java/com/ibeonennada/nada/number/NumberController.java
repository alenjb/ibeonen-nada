package com.ibeonennada.nada.number;

import jakarta.servlet.http.HttpSession;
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

    public NumberController(LottoNumberGenerator generator) {
        this.generator = generator;
    }

    /** 새로고침하거나 다른 화면에 다녀와도 유지되도록 뽑은 번호를 세션에 둔다. */
    @GetMapping("/")
    public String numbers(HttpSession session, Model model) {
        List<?> games = session.getAttribute(GAMES) instanceof List<?> saved ? saved : List.of();
        model.addAttribute(GAMES, games);
        model.addAttribute("count", games.isEmpty() ? DEFAULT_COUNT : games.size());
        model.addAttribute("maxGames", LottoNumberGenerator.MAX_GAMES);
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
}
