package lv.elker.web.security;

import lv.elker.web.repository.user.UserAccount;
import lv.elker.web.repository.user.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CompanyUserDetailServiceTest {

    @Test
    void loadUserByUsernameReturnsSavedAccountDetails() {
        UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
        CompanyUserDetailService service = new CompanyUserDetailService(userAccountRepository);
        String email = "mia@demo.test";
        String passwordHash = "encoded-test-password";
        UserAccount account = new UserAccount(email, passwordHash);
        when(userAccountRepository.findByEmailIgnoreCase("MIA@demo.test")).thenReturn(Optional.of(account));

        UserDetails user = service.loadUserByUsername("  MIA@demo.test  ");

        assertEquals(email, user.getUsername());
        assertEquals(passwordHash, user.getPassword());
        assertEquals(List.of("ROLE_CUSTOMER"), user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList());
    }

    @Test
    void loadUserByUsernameThrowsWhenAccountDoesNotExist() {
        UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
        CompanyUserDetailService service = new CompanyUserDetailService(userAccountRepository);
        String email = "missing@demo.test";
        when(userAccountRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername(email));
    }
}
