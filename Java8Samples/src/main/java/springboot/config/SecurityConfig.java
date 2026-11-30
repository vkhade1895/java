package springboot.config;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Spring Security for the API: who may call which URL, the two demo users, how passwords are
 * stored, and the JSON answers for 401 and 403.
 *
 * <p>Keywords: Spring Security, SecurityFilterChain, authorizeHttpRequests, HTTP Basic,
 * stateless, CSRF, BCryptPasswordEncoder, UserDetailsService, @EnableMethodSecurity, 401 vs 403,
 * AuthenticationEntryPoint, AccessDeniedHandler.
 *
 * <p>First written: 2026-12-01.
 */
// Who may do what:
//   GET /api/**                  anyone, no login (reading is public)
//   POST /api/categories         ADMIN only (a rule on the URL, below)
//   DELETE /api/products/{id}    ADMIN only (a rule on the method: @PreAuthorize in
//                                ProductService.delete)
//   other /api/** changes        any logged-in user (USER or ADMIN)
//   /hello, Swagger, H2 console  anyone
//
// 401 Unauthorized = we don't know who you are (no login, or a wrong password).
// 403 Forbidden    = we know who you are, but you are not allowed to do this.
//
// How it works: Spring Security is a chain of servlet filters that runs before Spring MVC.
// So a request that the URL rules below reject never reaches a controller, the interceptor
// or GlobalExceptionHandler. That's why this class writes its own 401 and 403 answers.
// (A 403 from @PreAuthorize comes later, from inside Spring MVC, so GlobalExceptionHandler
// writes that one.)
@Configuration
@EnableMethodSecurity   // turns on @PreAuthorize on methods (see ProductService.delete)
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF: another web site makes the user's browser send a request, and the
                // browser adds the user's login by itself: a session cookie, or an HTTP Basic
                // login typed into its pop-up. It's off here because every change is a JSON
                // POST, PUT, PATCH or DELETE. A form on another site can't send those, and
                // fetch() from another site would need CORS, which this app doesn't allow.
                .csrf(AbstractHttpConfigurer::disable)
                // STATELESS: no HTTP session; the client sends its login with every request
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // The H2 console shows its pages in frames from the same site
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                // The rules are checked from top to bottom; the first match wins
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/hello", "/error").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/categories").hasRole("ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().authenticated())
                // HTTP Basic: the client sends "Authorization: Basic <base64 of user:password>".
                // Simple to learn and test. Real APIs often use a JWT from a login server
                // instead (OAuth2), but the rules above stay the same.
                .httpBasic(basic -> basic.authenticationEntryPoint(notLoggedIn()))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(notLoggedIn())
                        .accessDeniedHandler(notAllowed()));
        return http.build();
    }

    // Two demo users, kept in memory. Real apps load users from a database or a login server,
    // and never put passwords in the code.
    @Bean
    UserDetailsService users(PasswordEncoder passwordEncoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("admin")
                        .password(passwordEncoder.encode("admin123"))
                        .roles("ADMIN")   // stored as the authority "ROLE_ADMIN"
                        .build(),
                User.withUsername("user")
                        .password(passwordEncoder.encode("user123"))
                        .roles("USER")
                        .build());
    }

    // BCrypt: a slow one-way hash with a random salt. Passwords are never stored as plain
    // text, and the same password gives a different hash every time.
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 401 in the same ProblemDetail format as the other errors. The WWW-Authenticate header
    // tells the client how to log in.
    private static AuthenticationEntryPoint notLoggedIn() {
        return (request, response, exception) -> {
            response.setHeader("WWW-Authenticate", "Basic realm=\"java-samples\"");
            writeProblem(response, HttpStatus.UNAUTHORIZED,
                    "Log in first: send a user name and password (HTTP Basic).");
        };
    }

    // 403 when a logged-in user breaks a URL rule
    private static AccessDeniedHandler notAllowed() {
        return (request, response, exception) -> writeProblem(response, HttpStatus.FORBIDDEN,
                "You are logged in, but you are not allowed to do this.");
    }

    private static void writeProblem(HttpServletResponse response, HttpStatus status,
                                     String detail) throws IOException {
        String json = """
                {"detail": "%s", "status": %d, "title": "%s"}"""
                .formatted(detail, status.value(), status.getReasonPhrase());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getOutputStream().write(json.getBytes(StandardCharsets.UTF_8));
    }
}
