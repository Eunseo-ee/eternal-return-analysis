package io.github.eunseoee.eternalreturnanalysis.client;

import io.github.eunseoee.eternalreturnanalysis.config.ErApiProperties;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** 이터널 리턴 Open API 클라이언트. 호출 1회 = 메서드 1회. 재시도/속도 제한은 하지 않는다. */
@Component
public class ErApiClient {
    private record Raw(int status, String body) {}

    private final RestClient rest;

    public ErApiClient(ErApiProperties props) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(props.connectTimeout()).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(props.readTimeout());
        this.rest = RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .defaultHeader("x-api-key", props.apiKey())
                .defaultHeader("Accept", "application/json")
                .build();
    }

    /** GET /v1/user/nickname?query= → {user:{userId, nickname}} */
    public UserRef findUserByNickname(String nickname) {
        JsonNode user = get("/v1/user/nickname?query={q}", nickname).path("user");
        String userId = user.path("userId").stringValue(null);
        String nick = user.path("nickname").stringValue(null);
        if (userId == null || nick == null) throw new ErApiFailureException("Response has no user.userId/nickname");
        return new UserRef(userId, nick);
    }

    /** GET /v1/user/games/uid/{userId}[?next=] → 경기 목록 한 페이지. next 는 서버가 준 커서를 그대로 넘긴다. */
    public JsonNode getUserGames(String userId, String next) {
        return next == null
                ? get("/v1/user/games/uid/{u}", userId)
                : get("/v1/user/games/uid/{u}?next={n}", userId, next);
    }

    /** GET /v1/games/{gameId} → 참가자 전원 결과. */
    public JsonNode getGame(long gameId) {
        return get("/v1/games/{g}", gameId);
    }

    private JsonNode get(String uriTemplate, Object... vars) {
        Raw raw;
        try {
            raw = rest.get().uri(uriTemplate, vars).exchange((req, res) ->
                    new Raw(res.getStatusCode().value(), new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8)));
        } catch (RuntimeException e) {
            // 메시지에는 예외 클래스명만. 요청 헤더(키)가 섞이지 않게 원인 메시지는 옮기지 않는다.
            throw new ErApiFailureException("API call failed: " + e.getClass().getSimpleName());
        }
        return ErApiResponseJudge.judge(raw.status(), raw.body());
    }

    public record UserRef(String userId, String nickname) {}
}
