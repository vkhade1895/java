package springboot.config;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Our own settings from application.yml (everything under "app"), as one typed object that is
 * checked when the app starts.
 *
 * <p>Keywords: @ConfigurationProperties, @Validated, record, type-safe configuration, relaxed
 * binding, fail fast.
 *
 * <p>First written: 2026-11-26.
 *
 * @param welcomeMessage from app.welcome-message
 * @param supportEmail   from app.support-email (both are shown by HelloController)
 */
// @ConfigurationProperties(prefix = "app"): fill this record from the "app" settings.
// "Relaxed binding": app.welcome-message in the yml file fills the welcomeMessage field.
// @Validated: check the values at startup. A blank message stops the app with a clear error,
// instead of failing later. JavaSamplesApplication registers this class with
// @ConfigurationPropertiesScan.
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(@NotBlank String welcomeMessage, @Email String supportEmail) {
}
