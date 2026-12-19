package io.github.eunseoee.eternalreturnanalysis.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ErApiResponseJudgeTest {

    @Test
    void ok_when_http200_and_code200() {
        assertThat(ErApiResponseJudge.judge(200, "{\"code\":200,\"message\":\"Success\"}").get("code").intValue())
                .isEqualTo(200);
    }

    @Test
    void http200_with_body_code404_is_not_found() {
        assertThatThrownBy(() -> ErApiResponseJudge.judge(200, "{\"code\":404,\"message\":\"Not Found\"}"))
                .isInstanceOf(ErNotFoundException.class);
    }

    @Test
    void http403_is_gateway_blocked_even_without_code() {
        assertThatThrownBy(() -> ErApiResponseJudge.judge(403, "{\"message\":\"Forbidden\"}"))
                .isInstanceOf(GatewayBlockedException.class);
    }

    @Test
    void http429_and_body_code429_are_rate_limited() {
        assertThatThrownBy(() -> ErApiResponseJudge.judge(429, "{\"message\":\"Too Many Requests\"}"))
                .isInstanceOf(RateLimitedException.class);
        assertThatThrownBy(() -> ErApiResponseJudge.judge(200, "{\"code\":429}"))
                .isInstanceOf(RateLimitedException.class);
    }

    @Test
    void http200_without_code_is_failure() {
        assertThatThrownBy(() -> ErApiResponseJudge.judge(200, "{\"message\":\"hi\"}"))
                .isInstanceOf(ErApiFailureException.class);
    }

    @Test
    void invalid_json_other_status_and_other_code_are_failures() {
        assertThatThrownBy(() -> ErApiResponseJudge.judge(200, "<html>")).isInstanceOf(ErApiFailureException.class);
        assertThatThrownBy(() -> ErApiResponseJudge.judge(500, "{}")).isInstanceOf(ErApiFailureException.class);
        assertThatThrownBy(() -> ErApiResponseJudge.judge(200, "{\"code\":500}")).isInstanceOf(ErApiFailureException.class);
    }
}
