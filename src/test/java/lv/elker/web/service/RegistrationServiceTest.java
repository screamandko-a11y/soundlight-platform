package lv.elker.web.service;

import lv.elker.web.repository.user.UserAccount;
import lv.elker.web.repository.user.UserAccountRepository;
import lv.elker.web.repository.user.UserRole;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationServiceTest {

    @Test
    void registerSavesCustomerWithNormalizedEmailAndPasswordHash() {
        UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        RegistrationService registrationService = new RegistrationService(userAccountRepository, passwordEncoder);
        String password = "test-passphrase";
        String passwordHash = "encoded-test-password";
        when(passwordEncoder.encode(password)).thenReturn(passwordHash);

        registrationService.register("  MIA@demo.test  ", password);

        ArgumentCaptor<UserAccount> accountCaptor = ArgumentCaptor.forClass(UserAccount.class);
        verify(userAccountRepository).save(accountCaptor.capture());
        UserAccount savedAccount = accountCaptor.getValue();

        assertEquals("mia@demo.test", savedAccount.getEmail());
        assertEquals(passwordHash, savedAccount.getPasswordHash());
        assertEquals(UserRole.CUSTOMER, savedAccount.getRole());
    }
}
