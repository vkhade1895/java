package springboot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * The starting point of a small Spring Boot web app: a products REST API with an H2 database.
 * Run it, then open http://localhost:8080/api/products in a browser.
 *
 * <p>Keywords: Spring Boot, @SpringBootApplication, SpringApplication.run, auto-configuration,
 * component scan, @ConfigurationPropertiesScan, embedded Tomcat.
 *
 * <p>First written: 2026-11-25.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class JavaSamplesApplication {

    // @SpringBootApplication = @SpringBootConfiguration + @EnableAutoConfiguration
    // + @ComponentScan. The scan looks in this package (springboot) and the packages below it
    // (controller, service, repository, config, ...), but not in the other study packages.
    //
    // @ConfigurationPropertiesScan finds the @ConfigurationProperties classes (AppProperties)
    // in the same packages and fills them from application.yml.

    public static void main(String[] args) {
        // Creates the beans, runs the auto-configuration and starts the embedded Tomcat server
        // on port 8080. The app keeps running until you stop it.
        SpringApplication.run(JavaSamplesApplication.class, args);
    }
}
