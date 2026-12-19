package io.github.eunseoee.eternalreturnanalysis.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Open API 접속 설정. apiKey 는 환경변수로만 주입하며 toString/로그에 노출하지 않는다. */
@ConfigurationProperties("er.api")
public record ErApiProperties(String baseUrl, String apiKey, Duration connectTimeout, Duration readTimeout) {
    @Override
    public String toString() {
        return "ErApiProperties[baseUrl=" + baseUrl + ", apiKey=***]";
    }
}
