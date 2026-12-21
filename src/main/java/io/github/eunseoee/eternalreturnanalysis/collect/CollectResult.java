package io.github.eunseoee.eternalreturnanalysis.collect;

/**
 * 수집 결과. 건수는 요청한 플레이어 기준이다.
 *
 * @param savedGames   이번 호출에서 이 플레이어의 결과를 새로 저장한 경기 수(경기 자체가 이미 있었어도 센다)
 * @param skippedGames 이 플레이어의 결과가 이미 저장돼 있어 건너뛴 경기 수
 * @param apiCalls     외부 API 호출 수
 */
public record CollectResult(int savedGames, int skippedGames, int apiCalls) {}
