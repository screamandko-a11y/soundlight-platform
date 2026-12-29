package lv.elker.web.service;

import lv.elker.web.dto.CurrentUserResponse;
import lv.elker.web.repository.user.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CurrentUserService {

    private final UserAccountRepository userAccountRepository;

    public CurrentUserService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    @Transactional(readOnly = true)
    public Optional<CurrentUserResponse> findByEmail(String email) {
        return userAccountRepository.findByEmailIgnoreCase(email)
                .map(account -> new CurrentUserResponse(account.getId(), account.getEmail(), account.getRole()));
    }
}
