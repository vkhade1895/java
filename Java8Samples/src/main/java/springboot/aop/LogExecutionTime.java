package springboot.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Put this on a method of a Spring bean to log how long the method takes.
 * LogExecutionTimeAspect does the work.
 *
 * <p>Keywords: custom annotation, @Target, @Retention, AOP pointcut, marker annotation.
 *
 * <p>First written: 2026-12-01.
 */
// @Target(METHOD): it can only go on methods.
// @Retention(RUNTIME): it is kept in the compiled class, so Spring can see it while the app runs.
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogExecutionTime {
}
