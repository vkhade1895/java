package springboot.bdd;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Tells Cucumber how to start Spring for the BDD tests: the real app on a free port, with the
 * in-memory database of the "test" profile.
 *
 * <p>Keywords: Cucumber, cucumber-spring, @CucumberContextConfiguration, @SpringBootTest,
 * RANDOM_PORT, @ActiveProfiles.
 *
 * <p>First written: 2026-11-30.
 */
// Exactly one class in the glue package must have @CucumberContextConfiguration. Cucumber then
// creates the step classes (like ApiSteps) as Spring beans, so they can use @Autowired.
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public class CucumberSpringConfiguration {
}
