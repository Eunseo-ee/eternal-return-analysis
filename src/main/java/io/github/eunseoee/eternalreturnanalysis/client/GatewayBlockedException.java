package io.github.eunseoee.eternalreturnanalysis.client;

/** HTTP 403: API 게이트웨이 관문 차단(키 없음/틀림/꺼짐). 본문에 code 필드가 없다. */
public class GatewayBlockedException extends ErApiException {
    public GatewayBlockedException() { super("API gateway rejected the request (HTTP 403): key missing, invalid or disabled"); }
}
