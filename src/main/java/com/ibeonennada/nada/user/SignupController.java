package com.ibeonennada.nada.user;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SignupController {
    private final SignupService signupService;

    public SignupController(SignupService signupService) {
        this.signupService = signupService;
    }

    @GetMapping("/signup")
    public String signupForm() { return "signup"; }

    @PostMapping("/signup")
    public String signup(@RequestParam String inviteCode,
                         @RequestParam String dhLoginId,
                         @RequestParam String password,
                         @RequestParam(required = false) String email,
                         @RequestParam(defaultValue = "false") boolean saveCredential,
                         @RequestParam(defaultValue = "") String lotteryPassword,
                         HttpServletRequest request,
                         Model model) {
        try {
            signupService.signup(request.getRemoteAddr(), inviteCode, dhLoginId, password, email,
                    saveCredential ? lotteryPassword : null);
            return "redirect:/login?signup=success";
        } catch (SignupException exception) {
            model.addAttribute("error", exception.getMessage());
            model.addAttribute("dhLoginId", dhLoginId);
            model.addAttribute("email", email);
            model.addAttribute("saveCredential", saveCredential);
            return "signup";
        }
    }
}
