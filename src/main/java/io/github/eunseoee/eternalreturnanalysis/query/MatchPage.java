package io.github.eunseoee.eternalreturnanalysis.query;

import java.time.Instant;
import java.util.List;

/** 전적 조회 응답. 화면에 쓰는 값만 담고 내부 PK 는 담지 않는다. page 는 0부터. */
public record MatchPage(int page, int size, long totalElements, long totalPages, List<Match> matches) {

    public record Match(Instant startedAt, int matchingMode, int matchingTeamMode, int characterNum, int rank,
                        boolean victory, int kills, int deaths, int assists, int mmrGain) {
    }
}
