package io.github.eunseoee.eternalreturnanalysis.web;

import io.github.eunseoee.eternalreturnanalysis.client.*;
import io.github.eunseoee.eternalreturnanalysis.collect.CollectAbortedException;
import io.github.eunseoee.eternalreturnanalysis.collect.CollectResult;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    /** 없는 닉네임 → 404. */
    @ExceptionHandler(ErNotFoundException.class)
    ResponseEntity<Map<String, Object>> notFound(ErNotFoundException e) {
        return body(HttpStatus.NOT_FOUND, "PLAYER_NOT_FOUND", "No player with that nickname", null);
    }

    /** 수집 중 업스트림 실패. 한도 초과는 429, 게이트웨이 차단/기타는 502. */
    @ExceptionHandler(CollectAbortedException.class)
    ResponseEntity<Map<String, Object>> aborted(CollectAbortedException e) {
        Throwable c = e.getCause();
        if (c instanceof RateLimitedException) {
            return body(HttpStatus.TOO_MANY_REQUESTS, "UPSTREAM_RATE_LIMITED", c.getMessage(), e.partial());
        }
        if (c instanceof GatewayBlockedException) {
            return body(HttpStatus.BAD_GATEWAY, "UPSTREAM_GATEWAY_BLOCKED", c.getMessage(), e.partial());
        }
        return body(HttpStatus.BAD_GATEWAY, "UPSTREAM_FAILURE", c.getMessage(), e.partial());
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus s, String error, String msg, CollectResult partial) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("error", error);
        m.put("message", msg);
        if (partial != null) m.put("progress", partial);
        return ResponseEntity.status(s).body(m);
    }
}
