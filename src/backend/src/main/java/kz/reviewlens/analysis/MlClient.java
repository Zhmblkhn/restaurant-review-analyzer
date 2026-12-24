package kz.reviewlens.analysis;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import kz.reviewlens.config.MlProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/** Client of the ML service, the contract is in docs/ml-service-api.yaml. */
@Component
@EnableConfigurationProperties(MlProperties.class)
public class MlClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);

    private final RestClient client;
    private final String modelVersion;

    public MlClient(RestClient.Builder builder, MlProperties properties) {
        // uvicorn does not support the HTTP/2 upgrade that Java sends by default
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(http);
        requestFactory.setReadTimeout(properties.timeout());
        this.client = builder.baseUrl(properties.url().toString()).requestFactory(requestFactory).build();
        this.modelVersion = StringUtils.hasText(properties.modelVersion()) ? properties.modelVersion() : null;
    }

    AnalyzeResponse analyze(List<AnalyzeRequest.Item> reviews) {
        return client.post()
                .uri("/predict")
                .body(new AnalyzeRequest(modelVersion, reviews))
                .retrieve()
                .body(AnalyzeResponse.class);
    }
}
