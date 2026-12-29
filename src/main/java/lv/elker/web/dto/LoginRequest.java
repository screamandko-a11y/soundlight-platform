package lv.elker.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {

    @NotBlank(message = "Enter your email address.")
    private String email;

    @NotBlank(message = "Enter your password.")
    private String password;
}
