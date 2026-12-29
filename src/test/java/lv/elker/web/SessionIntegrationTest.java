package lv.elker.web;

import jakarta.servlet.http.HttpSession;
import lv.elker.web.service.RegistrationService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
@Import(TestDatabase.class)
class SessionIntegrationTest {

    // Test the access rule before the real import endpoints exist.
    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class SessionTestController {
        @GetMapping("/api/admin/check")
        public String check() {
            return "OK";
        }

        @GetMapping(value = "/admin/check", produces = "text/html")
        public String adminPage() {
            return "<h1>Staff</h1>";
        }

        @PostMapping("/api/test/short-session")
        public void expireAfterOneSecond(HttpSession session) {
            session.setMaxInactiveInterval(1);
        }
    }

    @BeforeAll
    static void createAccounts(@Autowired RegistrationService registration, @Autowired JdbcTemplate jdbc) {
        registration.register("customer@example.test", "session-test-password");
        registration.register("admin@example.test", "session-test-password");
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE email = ?", "admin@example.test");
    }

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper mapper;

    private final CookieManager cookies = new CookieManager();
    private final HttpClient browser = HttpClient.newBuilder().cookieHandler(cookies).build();

    @Test
    void loginChangesSessionIdAndLogoutInvalidatesIt() throws Exception {
        String guestToken = csrfToken();
        String guestId = sessionId();
        assertThat(login("customer@example.test", "session-test-password", guestToken).statusCode()).isEqualTo(200);
        String signedInId = sessionId();
        assertThat(signedInId).isNotEqualTo(guestId);

        assertThat(get("/api/me").body()).contains("customer@example.test");
        assertThat(get("/api/me").statusCode()).isEqualTo(200);
        assertThat(post("/api/auth/logout", "", guestToken).statusCode()).isEqualTo(403);
        assertThat(get("/api/me").statusCode()).isEqualTo(200);

        HttpResponse<String> logout = post("/api/auth/logout", "", csrfToken());
        assertThat(logout.statusCode()).isEqualTo(204);
        assertThat(cookies.getCookieStore().getCookies()).isEmpty();
        assertThat(get("/api/me").statusCode()).isEqualTo(401);

        // Check the server invalidated the session even if a client retained the cookie.
        HttpRequest staleSession = request("/api/me").header("Cookie", "JSESSIONID=" + signedInId).build();
        assertThat(HttpClient.newHttpClient().send(staleSession, HttpResponse.BodyHandlers.ofString()).statusCode())
                .isEqualTo(401);
    }

    @ParameterizedTest
    @CsvSource({"customer@example.test, incorrect", "unknown@example.test, session-test-password"})
    void invalidCredentialsGiveTheSameError(String email, String password) throws Exception {
        HttpResponse<String> result = login(email, password, csrfToken());
        assertThat(result.statusCode()).isEqualTo(401);
        assertThat(mapper.readTree(result.body()).get("detail").asString()).isEqualTo("Invalid email or password.");
        assertThat(get("/api/me").statusCode()).isEqualTo(401);
    }

    @Test
    void expiredSessionRequiresLoginAgain() throws Exception {
        assertThat(login("customer@example.test", "session-test-password", csrfToken()).statusCode()).isEqualTo(200);
        assertThat(post("/api/test/short-session", "", csrfToken()).statusCode()).isEqualTo(200);
        Thread.sleep(1500);
        assertThat(get("/api/me").statusCode()).isEqualTo(401);
    }

    @Test
    void malformedLoginAndMissingTokenReturnProblemDetails() throws Exception {
        HttpResponse<String> malformed = post("/api/auth/login", "{", csrfToken());
        assertThat(malformed.statusCode()).isEqualTo(400);
        assertThat(mapper.readTree(malformed.body()).get("status").asInt()).isEqualTo(400);

        HttpResponse<String> denied = post("/api/auth/login", "{}", null);
        assertThat(denied.statusCode()).isEqualTo(403);
        assertThat(mapper.readTree(denied.body()).get("detail").asString()).isEqualTo("Missing or invalid CSRF token.");
    }

    @Test
    void loginRequiresAValidCsrfTokenAndGuestCannotLogOut() throws Exception {
        assertThat(login("customer@example.test", "session-test-password", null).statusCode()).isEqualTo(403);
        assertThat(login("customer@example.test", "session-test-password", "invalid").statusCode()).isEqualTo(403);
        assertThat(post("/api/auth/logout", "", csrfToken()).statusCode()).isEqualTo(401);
        assertThat(cookies.getCookieStore().getCookies()).isNotEmpty();
    }

    @Test
    void logoutWithoutCsrfReturnsForbidden() throws Exception {
        assertThat(login("customer@example.test", "session-test-password", csrfToken()).statusCode()).isEqualTo(200);
        assertThat(post("/api/auth/logout", "", null).statusCode()).isEqualTo(403);
        assertThat(get("/api/me").statusCode()).isEqualTo(200);
    }

    @Test
    void csrfTokenCannotBeUsedInAnotherSession() throws Exception {
        String firstToken = csrfToken();
        String firstSession = sessionId();

        cookies.getCookieStore().removeAll();
        String secondToken = csrfToken();
        assertThat(sessionId()).isNotEqualTo(firstSession);

        assertThat(login("customer@example.test", "session-test-password", firstToken).statusCode()).isEqualTo(403);
        assertThat(get("/api/me").statusCode()).isEqualTo(401);
        assertThat(login("customer@example.test", "session-test-password", secondToken).statusCode()).isEqualTo(200);
    }

    @Test
    void customerCannotOpenAdminPage() throws Exception {
        assertThat(login("customer@example.test", "session-test-password", csrfToken()).statusCode()).isEqualTo(200);
        assertThat(get("/admin/check").statusCode()).isEqualTo(403);
    }

    @Test
    void loginRejectsMissingPassword() throws Exception {
        HttpResponse<String> result = post("/api/auth/login", """
                {"email":"customer@example.test"}
                """, csrfToken());
        assertThat(result.statusCode()).isEqualTo(400);
        assertThat(mapper.readTree(result.body()).get("errors").get(0).asString()).isEqualTo("Enter your password.");
        assertThat(get("/api/me").statusCode()).isEqualTo(401);
    }

    @Test
    void onlyAdminCanOpenStaffRoutes() throws Exception {
        assertThat(get("/api/admin/check").statusCode()).isEqualTo(401);
        assertThat(login("customer@example.test", "session-test-password", csrfToken()).statusCode()).isEqualTo(200);
        assertThat(get("/api/admin/check").statusCode()).isEqualTo(403);
        assertThat(post("/api/auth/logout", "", csrfToken()).statusCode()).isEqualTo(204);
        assertThat(login("admin@example.test", "session-test-password", csrfToken()).statusCode()).isEqualTo(200);
        assertThat(get("/api/admin/check").statusCode()).isEqualTo(200);
        assertThat(get("/admin/check").statusCode()).isEqualTo(200);
    }

    private String csrfToken() throws Exception {
        HttpResponse<String> result = get("/api/auth/csrf");
        assertThat(result.statusCode()).isEqualTo(200);
        JsonNode csrf = mapper.readTree(result.body());
        assertThat(csrf.get("headerName").asString()).isEqualTo("X-CSRF-TOKEN");
        return csrf.get("token").asString();
    }

    private String sessionId() {
        var cookie = cookies.getCookieStore().getCookies().stream()
                .filter(item -> item.getName().equals("JSESSIONID")).findFirst().orElseThrow();
        assertThat(cookie.isHttpOnly()).isTrue();
        return cookie.getValue();
    }

    private HttpResponse<String> login(String email, String password, String token) throws Exception {
        String body = mapper.writeValueAsString(Map.of("email", email, "password", password));
        return post("/api/auth/login", body, token);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return browser.send(request(path).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body, String token) throws Exception {
        HttpRequest.Builder request = request(path).header("Content-Type", "application/json");
        if (token != null) {
            request.header("X-CSRF-TOKEN", token);
        }
        return browser.send(request.POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
