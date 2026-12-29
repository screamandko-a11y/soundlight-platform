package lv.elker.web.service;

import lv.elker.web.repository.user.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationServiceTest {

    private final UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final RegistrationService registrationService = new RegistrationService(userAccountRepository, passwordEncoder);

    @Test
    void registerSavesCustomerWithNormalizedEmailAndPasswordHash() {
        String email = "mia@demo.test";
        String password = "test-passphrase";
        String passwordHash = "encoded-test-password";
        when(passwordEncoder.encode(password)).thenReturn(passwordHash);
        when(userAccountRepository.insertCustomerIfAbsent(email, passwordHash)).thenReturn(1);

        registrationService.register("  MIA@demo.test  ", password);

        verify(userAccountRepository).insertCustomerIfAbsent(email, passwordHash);
    }

    @Test
    void registerRejectsAnEmailWhenNoRowWasInserted() {
        when(passwordEncoder.encode("test-passphrase")).thenReturn("hash");
        when(userAccountRepository.insertCustomerIfAbsent("mia@demo.test", "hash")).thenReturn(0);

        assertThrows(DuplicateEmailException.class,
                () -> registrationService.register("MIA@demo.test", "test-passphrase"));
    }
}
