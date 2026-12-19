package io.github.eunseoee.eternalreturnanalysis.client;

/** 위 세 종류가 아닌 모든 실패(기타 HTTP 상태, code 누락/이상, 네트워크 오류, 파싱 실패). */
public class ErApiFailureException extends ErApiException {
    public ErApiFailureException(String message) { super(message); }
    public ErApiFailureException(String message, Throwable cause) { super(message, cause); }
}
