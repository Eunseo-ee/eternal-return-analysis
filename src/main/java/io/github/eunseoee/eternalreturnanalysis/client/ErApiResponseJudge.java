package io.github.eunseoee.eternalreturnanalysis.client;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 응답 판정: HTTP 상태 먼저, 본문 code 다음. code 가 없으면 실패로 본다.
 * 순수 함수라 HTTP 없이 단위 테스트한다.
 */
public final class ErApiResponseJudge {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private ErApiResponseJudge() {}

    /** 정상이면 파싱된 본문을, 아니면 실패 종류에 맞는 예외를 던진다. */
    public static JsonNode judge(int httpStatus, String body) {
        if (httpStatus == 403) throw new GatewayBlockedException();
        if (httpStatus == 429) throw new RateLimitedException("HTTP status");
        if (httpStatus != 200) throw new ErApiFailureException("Unexpected HTTP status " + httpStatus);

        JsonNode root;
        try {
            root = MAPPER.readTree(body);
        } catch (RuntimeException e) {
            throw new ErApiFailureException("Response body is not valid JSON", e);
        }
        JsonNode code = root == null ? null : root.get("code");
        if (code == null || !code.isIntegralNumber()) {
            throw new ErApiFailureException("Response body has no numeric 'code'");
        }
        return switch (code.intValue()) {
            case 200 -> root;
            case 404 -> throw new ErNotFoundException();
            case 429 -> throw new RateLimitedException("body code");
            default -> throw new ErApiFailureException("Unexpected body code " + code.intValue());
        };
    }
}
