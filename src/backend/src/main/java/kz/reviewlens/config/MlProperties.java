package kz.reviewlens.config;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Model version is empty when the ML service should use its default model. */
@ConfigurationProperties("reviewlens.ml")
public record MlProperties(URI url, String modelVersion, Duration timeout) {
}
