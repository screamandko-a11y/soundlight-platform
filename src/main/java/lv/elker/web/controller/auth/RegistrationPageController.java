package lv.elker.web.controller.auth;

import jakarta.validation.Valid;
import lv.elker.web.dto.RegistrationRequest;
import lv.elker.web.service.RegistrationService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RegistrationPageController {

    private final RegistrationService registrationService;

    public RegistrationPageController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/register")
    public String showForm(Model model) {
        model.addAttribute("registration", new RegistrationRequest());
        return "register";
    }

    @PostMapping("/register")
    public String submitForm(
            @Valid @ModelAttribute("registration") RegistrationRequest request,
            BindingResult errors,
            RedirectAttributes redirectAttributes
    ) {
        if (errors.hasErrors()) {
            return "register";
        }

        try {
            registrationService.register(request.getEmail(), request.getPassword());
        } catch (DataIntegrityViolationException exception) {
            errors.reject("registration.failed", "We couldn't create the account. Check your email and try again.");
            return "register";
        }

        redirectAttributes.addFlashAttribute("accountCreated", true);
        return "redirect:/register";
    }
}