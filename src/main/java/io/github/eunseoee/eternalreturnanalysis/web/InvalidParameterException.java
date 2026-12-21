package io.github.eunseoee.eternalreturnanalysis.web;

/** 요청 파라미터가 허용 범위를 벗어남 → 400. */
class InvalidParameterException extends RuntimeException {
    InvalidParameterException(String message) { super(message); }
}
