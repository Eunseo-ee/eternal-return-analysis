package io.github.eunseoee.eternalreturnanalysis.client;

/** Open API 호출 실패의 기반 타입. 메시지에는 키/요청 헤더를 절대 넣지 않는다. */
public class ErApiException extends RuntimeException {
    public ErApiException(String message) { super(message); }
    public ErApiException(String message, Throwable cause) { super(message, cause); }
}
