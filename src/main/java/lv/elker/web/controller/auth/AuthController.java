package lv.elker.web.controller.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lv.elker.web.dto.CsrfResponse;
import lv.elker.web.dto.CurrentUserResponse;
import lv.elker.web.dto.LoginRequest;
import lv.elker.web.dto.RegistrationRequest;
import lv.elker.web.service.CurrentUserService;
import lv.elker.web.service.DuplicateEmailException;
import lv.elker.web.service.RegistrationService;
import lv.elker.web.service.SessionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final RegistrationService registrationService;
    private final CurrentUserService currentUserService;
    private final SessionService sessionService;

    public AuthController(RegistrationService registrationService,
                          CurrentUserService currentUserService,
                          SessionService sessionService) {
        this.registrationService = registrationService;
        this.currentUserService = currentUserService;
        this.sessionService = sessionService;
    }

    @GetMapping("/auth/csrf")
    public CsrfResponse csrf(CsrfToken csrfToken) {
        return new CsrfResponse(csrfToken.getHeaderName(), csrfToken.getToken());
    }

    @PostMapping("/auth/login")
    public void login(@Valid @RequestBody LoginRequest credentials,
                      HttpServletRequest request, HttpServletResponse response) {
        sessionService.login(credentials.getEmail(), credentials.getPassword(), request, response);
    }

    @GetMapping("/me")
    public CurrentUserResponse currentUser(Principal principal) {
        return currentUserService.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue."));
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegistrationRequest request) {
        registrationService.register(request.getEmail(), request.getPassword());
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail invalidCredentials() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    }

    @ExceptionHandler(DuplicateEmailException.class)
    public ProblemDetail duplicateEmail(DuplicateEmailException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidCredentialsInput(MethodArgumentNotValidException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Check your email and password.");
        problem.setProperty("errors", exception.getBindingResult().getAllErrors().stream()
                .map(error -> error.getDefaultMessage())
                .distinct()
                .toList());
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail invalidJson() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Send a JSON object with an email and a password.");
    }
}
