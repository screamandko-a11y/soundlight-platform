package lv.elker.web.dto;

import lombok.Getter;
import lv.elker.web.repository.user.UserRole;

@Getter
public class CurrentUserResponse {

    private final Long id;
    private final String email;
    private final UserRole role;

    public CurrentUserResponse(Long id, String email, UserRole role) {
        this.id = id;
        this.email = email;
        this.role = role;
    }
}
