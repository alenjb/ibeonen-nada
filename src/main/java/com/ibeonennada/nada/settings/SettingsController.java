package com.ibeonennada.nada.settings;

import com.ibeonennada.nada.credential.CredentialException;
import com.ibeonennada.nada.credential.CredentialService;
import com.ibeonennada.nada.notification.EmailSender;
import com.ibeonennada.nada.push.PushClient;
import com.ibeonennada.nada.user.EmailAddress;
import com.ibeonennada.nada.user.User;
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
    private final EmailSender emailSender;
    private final PushClient pushClient;

    public SettingsController(UserRepository users, CredentialService credentials, EmailSender emailSender,
                              PushClient pushClient) {
        this.users = users;
        this.credentials = credentials;
        this.emailSender = emailSender;
        this.pushClient = pushClient;
    }

    @GetMapping("/settings")
    public String settings(Principal principal, Model model) {
        User user = users.getCurrent(principal);
        model.addAttribute("credentialSaved", credentials.isSaved(user.getId()));
        model.addAttribute("email", user.getEmail());
        model.addAttribute("emailAvailable", emailSender.isAvailable());
        model.addAttribute("pushPublicKey", pushClient.isAvailable() ? pushClient.publicKey() : "");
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

    @PostMapping("/settings/email")
    public String updateEmail(@RequestParam(defaultValue = "false") boolean emailEnabled,
                              @RequestParam(defaultValue = "") String email,
                              Principal principal, RedirectAttributes redirect) {
        String address = email.trim();
        if (emailEnabled && !EmailAddress.isValid(address)) {
            redirect.addFlashAttribute("emailError", "이메일 주소를 확인해 주세요.");
            return "redirect:/settings";
        }
        User user = users.getCurrent(principal);
        user.changeEmail(emailEnabled ? address : null);
        users.save(user);
        redirect.addFlashAttribute("emailNotice", emailEnabled ? "이메일 알림을 켰어요." : "이메일 알림을 껐어요.");
        return "redirect:/settings";
    }

    private long userId(Principal principal) {
        return users.getCurrent(principal).getId();
    }
}
