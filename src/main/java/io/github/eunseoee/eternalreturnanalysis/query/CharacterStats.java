package io.github.eunseoee.eternalreturnanalysis.query;

import java.util.List;

/**
 * 캐릭터 통계 응답. sampleSize 는 필터를 적용한 game_player 행 수(픽률의 분모)다.
 * winRate, pickRate 는 0~1 비율.
 */
public record CharacterStats(int matchingMode, int matchingTeamMode, long sampleSize, List<Entry> characters) {

    public record Entry(int characterNum, long games, double winRate, double averageRank, double pickRate) {
    }
}
