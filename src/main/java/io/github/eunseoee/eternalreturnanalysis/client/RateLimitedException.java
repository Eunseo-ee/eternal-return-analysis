package io.github.eunseoee.eternalreturnanalysis.client;

/** 429: 초당 또는 일일 호출 한도 초과. 이번 범위에서는 재시도하지 않고 실패로 처리한다. */
public class RateLimitedException extends ErApiException {
    public RateLimitedException(String where) { super("API rate limit exceeded (429, " + where + ")"); }
}
