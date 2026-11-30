package springboot.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import springboot.config.AppProperties;

/**
 * A small REST endpoint to see the app working: GET /hello returns a welcome message from the
 * configuration. It reads one setting with @Value and the others with @ConfigurationProperties.
 *
 * <p>Keywords: @RestController, @GetMapping, @Value, @ConfigurationProperties, constructor
 * injection, profiles, produces.
 *
 * <p>First written: 2026-11-25.
 */
@Tag(name = "Hello", description = "Check that the app is running")
@RestController
public class HelloController {

    private final AppProperties appProperties;
    private final String appName;

    // Constructor injection: Spring calls this constructor and passes in the bean and the value.
    // With only one constructor, @Autowired isn't needed. The fields can be final.
    //
    // Two ways to read settings from application.yml:
    //   @Value("${...}")          - one value at a time, by its full name
    //   @ConfigurationProperties  - a whole group ("app.*") as one typed and checked object
    public HelloController(AppProperties appProperties,
                           @Value("${spring.application.name}") String appName) {
        this.appProperties = appProperties;
        this.appName = appName;
    }

    // @RestController = @Controller + @ResponseBody: what the method returns is sent back as
    // the response body (here, plain text). It is not the name of a web page.
    // produces = text/plain says so in the Swagger spec too. Without it, the spec would say
    // JSON, the default set in application.yml (springdoc.default-produces-media-type).
    @Operation(summary = "A welcome message from the configuration")
    @GetMapping(value = "/hello", produces = MediaType.TEXT_PLAIN_VALUE)
    public String hello() {
        // The dev profile (application-dev.yml) changes the message, so you can see which
        // profile is active
        return appProperties.welcomeMessage() + " (app: " + appName
                + ", help: " + appProperties.supportEmail() + ")";
    }
}
