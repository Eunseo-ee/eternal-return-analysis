package io.github.eunseoee.eternalreturnanalysis.client;

/** HTTP 200 이지만 본문 code 가 404: 앱 처리 후 대상 없음. */
public class ErNotFoundException extends ErApiException {
    public ErNotFoundException() { super("Not found (body code 404)"); }
}
