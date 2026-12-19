package io.github.eunseoee.eternalreturnanalysis.collect;

/** 수집 중 API 실패로 중단. 중단 시점까지의 진행 상황(이미 커밋된 저장 건수 포함)을 담는다. */
public class CollectAbortedException extends RuntimeException {
    private final transient CollectResult partial;

    public CollectAbortedException(Throwable cause, CollectResult partial) {
        super("Collection aborted: " + cause.getMessage(), cause);
        this.partial = partial;
    }

    public CollectResult partial() { return partial; }
}
