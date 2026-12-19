package io.github.eunseoee.eternalreturnanalysis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 수집 설정. maxGames: 한 번의 수집에서 살펴볼 최근 경기 수 상한. */
@ConfigurationProperties("er.collect")
public record CollectProperties(int maxGames) {
}
