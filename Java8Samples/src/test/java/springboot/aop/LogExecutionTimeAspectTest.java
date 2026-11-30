package springboot.aop;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.ActiveProfiles;
import springboot.service.ProductService;

/**
 * Checks that LogExecutionTimeAspect runs around a method marked with @LogExecutionTime, by
 * reading the log output.
 *
 * <p>Keywords: AOP, @Aspect, @Around, OutputCaptureExtension, CapturedOutput, @SpringBootTest.
 *
 * <p>First written: 2026-12-01.
 */
// OutputCaptureExtension catches everything printed to the console during the test, including
// log lines, and passes it in as CapturedOutput.
@SpringBootTest
@AutoConfigureTestDatabase
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class LogExecutionTimeAspectTest {

    @Autowired
    private ProductService productService;

    @Test
    void logsHowLongTheMethodTook(CapturedOutput output) {
        productService.findAll(null);

        assertThat(output).contains("ProductService.findAll(..) took");
    }
}
