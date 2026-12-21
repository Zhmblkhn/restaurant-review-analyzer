package kz.reviewlens.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Background jobs. Tests turn them off and call the workers directly. */
@Configuration
@EnableScheduling
@ConditionalOnBooleanProperty(name = "reviewlens.jobs.enabled", matchIfMissing = true)
public class SchedulingConfig {
}
