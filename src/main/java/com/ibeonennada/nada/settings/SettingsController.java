package com.ibeonennada.nada.settings;

import com.ibeonennada.nada.credential.CredentialException;
import com.ibeonennada.nada.credential.CredentialService;
import com.ibeonennada.nada.user.UserRepository;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SettingsController {
    private final UserRepository users;
    private final CredentialService credentials;

    public SettingsController(UserRepository users, CredentialService credentials) {
        this.users = users;
        this.credentials = credentials;
    }

    @GetMapping("/settings")
    public String settings(Principal principal, Model model) {
        model.addAttribute("credentialSaved", credentials.isSaved(userId(principal)));
        return "settings";
    }

    @PostMapping("/settings/credential")
    public String updateCredential(@RequestParam(defaultValue = "false") boolean saveCredential,
                                   @RequestParam(required = false) String lotteryPassword,
                                   Principal principal, RedirectAttributes redirect) {
        long userId = userId(principal);
        if (!saveCredential) {
            credentials.delete(userId);
            redirect.addFlashAttribute("notice", "지금은 저장하지 않아요. 구매할 때마다 입력해 주세요.");
            return "redirect:/settings";
        }
        try {
            credentials.save(userId, lotteryPassword);
            redirect.addFlashAttribute("notice", "동행복권 비밀번호를 암호화해서 저장했어요.");
        } catch (CredentialException exception) {
            redirect.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/settings";
    }

    private long userId(Principal principal) {
        return users.findByDhLoginId(principal.getName()).orElseThrow().getId();
    }
}
