package kz.reviewlens.config;

import java.util.Arrays;
import java.util.function.Function;
import kz.reviewlens.dto.TrendInterval;
import kz.reviewlens.model.AspectCode;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Platform;
import kz.reviewlens.model.Polarity;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Query parameters use the same codes as JSON, for example language=mixed_ru_kk. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, Platform.class, code -> find(Platform.values(), Platform::getCode, code));
        registry.addConverter(String.class, Language.class, code -> find(Language.values(), Language::getCode, code));
        registry.addConverter(String.class, Polarity.class, code -> find(Polarity.values(), Polarity::getCode, code));
        registry.addConverter(
                String.class, AspectCode.class, code -> find(AspectCode.values(), AspectCode::getCode, code));
        registry.addConverter(String.class, TrendInterval.class,
                code -> find(TrendInterval.values(), TrendInterval::getCode, code));
    }

    private static <T> T find(T[] values, Function<T, String> getCode, String code) {
        if (code.isEmpty()) {
            return null;
        }
        return Arrays.stream(values)
                .filter(value -> getCode.apply(value).equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown value"));
    }
}
