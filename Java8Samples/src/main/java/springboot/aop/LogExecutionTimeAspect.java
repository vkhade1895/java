package springboot.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * An aspect that logs how long every method marked with @LogExecutionTime takes, without
 * changing those methods.
 *
 * <p>Keywords: AOP, @Aspect, @Around, ProceedingJoinPoint, pointcut, advice, join point,
 * cross-cutting concern, Spring proxy.
 *
 * <p>First written: 2026-12-01.
 */
// AOP (aspect-oriented programming) puts code that many methods need (logging, timing,
// security, transactions) in one place, instead of copying it into every method.
//   Aspect     - this class: the shared code
//   Advice     - the method below: what to run (@Before, @After, @AfterReturning,
//                @AfterThrowing or @Around)
//   Pointcut   - the expression in @Around: which methods it applies to
//   Join point - one call of one of those methods
// Spring does it with a proxy around the bean, like @Transactional. So it has the same traps:
// it doesn't work for calls from the same class, or for private or final methods.
@Aspect
@Component
public class LogExecutionTimeAspect {

    private static final Logger log = LoggerFactory.getLogger(LogExecutionTimeAspect.class);

    // @Around runs before AND after the method. proceed() calls the real method.
    @Around("@annotation(springboot.aop.LogExecutionTime)")
    public Object logTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            log.info("{} took {} ms", joinPoint.getSignature().toShortString(), millis);
        }
    }
}
