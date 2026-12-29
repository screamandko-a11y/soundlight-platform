package lv.elker.web;

import lv.elker.web.repository.user.UserAccount;
import lv.elker.web.repository.user.UserAccountRepository;
import lv.elker.web.repository.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
class AccountIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository accounts;

    @Autowired
    private PasswordEncoder encoder;

    @Test
    void guestCannotReadProfile() throws Exception {
        mockMvc.perform(get("/api/me").accept(MediaType.TEXT_HTML))
                .andExpect(status().isUnauthorized())
                .andExpect(result -> assertThat(result.getRequest().getSession(false)).isNull());
    }

    @Test
    void registeredCustomerSeesOnlyTheirOwnProfileAfterLogin() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"  MIA@example.test  ","password":"test-passphrase","role":"ADMIN"}
                                """))
                .andExpect(status().isCreated());

        UserAccount mia = accounts.findByEmailIgnoreCase("mia@example.test").orElseThrow();
        assertThat(mia.getEmail()).isEqualTo("mia@example.test");
        assertThat(mia.getRole()).isEqualTo(UserRole.CUSTOMER);
        assertThat(encoder.matches("test-passphrase", mia.getPasswordHash())).isTrue();

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"password\"")));

        MockHttpSession session = (MockHttpSession) mockMvc.perform(
                        formLogin().user("mia@example.test").password("test-passphrase"))
                .andExpect(redirectedUrl("/equipment"))
                .andReturn().getRequest().getSession(false);

        mockMvc.perform(get("/api/me").session(session).param("email", "other@example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.*", hasSize(3)))
                .andExpect(jsonPath("$.id").value(mia.getId().intValue()))
                .andExpect(jsonPath("$.email").value("mia@example.test"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void duplicateEmailIsRejectedByBothRoutesWithoutChangingPassword() throws Exception {
        String email = "sam@example.test";
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", email).param("password", "original-password"))
                .andExpect(redirectedUrl("/register"));
        String originalHash = accounts.findByEmailIgnoreCase(email).orElseThrow().getPasswordHash();

        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"SAM@example.test","password":"replacement-password"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An account with this email already exists."));

        mockMvc.perform(post("/register").with(csrf())
                        .param("email", " Sam@EXAMPLE.test ").param("password", "replacement-password"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registration", "email"))
                .andExpect(content().string(containsString("An account with this email already exists.")))
                .andExpect(content().string(not(containsString("replacement-password"))));

        assertThat(accounts.findByEmailIgnoreCase(email).orElseThrow().getPasswordHash()).isEqualTo(originalHash);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"email\":\"invalid\",\"password\":\"test-passphrase\"}",
            "{\"email\":\"invalid@example.test\",\"password\":\"short\"}",
            "{\"email\":\"invalid@example.test\",\"password\":\"        \"}",
            "{}"
    })
    void invalidRegistrationReturnsBadRequest(String body) throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isNotEmpty())
                .andExpect(content().string(not(containsString("test-passphrase"))))
                .andExpect(content().string(not(containsString("short"))));
        assertThat(accounts.findByEmailIgnoreCase("invalid@example.test")).isEmpty();
    }

    @Test
    void registrationRejectsBlankEmail() throws Exception {
        assertRegistrationError("""
                {"email":"   ","password":"test-passphrase"}
                """, "Enter your email address.");
    }

    @Test
    void registrationRejectsMissingPassword() throws Exception {
        assertRegistrationError("""
                {"email":"missing-password@example.test"}
                """, "Enter a password.");
    }

    @Test
    void registrationRejectsEmailOver254Characters() throws Exception {
        // Keep each domain label within 63 characters to test the overall length limit.
        String email = "a".repeat(64) + "@" + ("b".repeat(63) + ".").repeat(2) + "c".repeat(57) + ".test";
        assertThat(email).hasSize(255);
        assertRegistrationError("""
                {"email":"%s","password":"test-passphrase"}
                """.formatted(email), "Email must be at most 254 characters.");
    }

    private void assertRegistrationError(String body, String message) throws Exception {
        long before = accounts.count();
        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem(message)));
        assertThat(accounts.count()).isEqualTo(before);
    }

    @Test
    void registrationRejectsInvalidJson() throws Exception {
        long before = accounts.count();
        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Send a JSON object with an email and a password."));
        assertThat(accounts.count()).isEqualTo(before);
    }

    @Test
    void registrationAcceptsEightCharacterPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"eight@example.test","password":"Abcd1234"}
                                """))
                .andExpect(status().isCreated());

        assertThat(accounts.findByEmailIgnoreCase("eight@example.test")).isPresent();
    }

    @Test
    void registrationRejectsSevenCharacterPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"seven@example.test","password":"Abcd123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("Password must be at least 8 characters."));

        assertThat(accounts.findByEmailIgnoreCase("seven@example.test")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
            "a, 72, valid72@example.test",
            "ā, 36, valid72utf8@example.test"
    })
    void registrationAccepts72BytePassword(String character, int count, String email) throws Exception {
        String password = character.repeat(count);
        assertThat(password.getBytes(StandardCharsets.UTF_8)).hasSize(72);

        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isCreated());

        assertThat(accounts.findByEmailIgnoreCase(email)).isPresent();
    }

    @ParameterizedTest
    @CsvSource({
            "a, 73, 73, invalid73@example.test",
            "ā, 37, 74, invalid74@example.test"
    })
    void registrationRejectsPasswordsOver72Bytes(String character, int count, int bytes, String email) throws Exception {
        String password = character.repeat(count);
        assertThat(password.getBytes(StandardCharsets.UTF_8)).hasSize(bytes);

        mockMvc.perform(post("/api/auth/register").with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value("Password must fit within 72 bytes."));

        assertThat(accounts.findByEmailIgnoreCase(email)).isEmpty();
    }

    @Test
    void formExplainsThePasswordByteLimit() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", "limit@example.test").param("password", "ā".repeat(37)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Password must fit within 72 bytes.")));
        assertThat(accounts.findByEmailIgnoreCase("limit@example.test")).isEmpty();
    }

    @Test
    void registrationRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"blocked@example.test","password":"test-passphrase"}
                                """))
                .andExpect(status().isForbidden());
        assertThat(accounts.findByEmailIgnoreCase("blocked@example.test")).isEmpty();
    }
}
