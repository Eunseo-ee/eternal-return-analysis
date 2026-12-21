package io.github.eunseoee.eternalreturnanalysis.collect;

import io.github.eunseoee.eternalreturnanalysis.domain.*;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/**
 * DB 쓰기 전담(짧은 트랜잭션). HTTP 호출은 이 안에서 하지 않는다.
 * 의도적으로 "조회 후 저장"만 한다. 동시 수집 경합(upsert/락)은 2차에서 다룬다.
 */
@Component
public class CollectStore {
    private static final DateTimeFormatter ER_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");

    private final PlayerRepository players;
    private final GameRepository games;
    private final GamePlayerRepository gamePlayers;
    private final Clock clock;

    public CollectStore(PlayerRepository players, GameRepository games, GamePlayerRepository gamePlayers, Clock clock) {
        this.players = players; this.games = games; this.gamePlayers = gamePlayers; this.clock = clock;
    }

    /**
     * 안정적인 사람 식별자가 없어(userId 는 조회마다 바뀜) 현재 닉네임 단위로만 player 를 찾는다.
     * 같은 닉네임 행이 있으면 id 가 가장 작은 행을 그대로 쓰고, 없으면 새로 만든다.
     * 알려진 한계(개명 후 닉네임 재사용 시 경기가 섞임)는 docs/known-limitations.md 참고.
     */
    @Transactional
    public Player savePlayer(String currentNickname) {
        return players.findFirstByNicknameOrderByIdAsc(currentNickname)
                .orElseGet(() -> players.save(new Player(currentNickname)));
    }

    @Transactional
    public void markCollected(Long playerId) {
        players.findById(playerId).ifPresent(p -> p.setLastCollectedAt(Instant.now(clock)));
    }

    @Transactional(readOnly = true)
    public boolean isStored(long gameId, Long playerId) {
        return gamePlayers.existsByGame_GameIdAndPlayer_Id(gameId, playerId);
    }

    /**
     * 플레이어의 경기 결과 1건 저장. listEntry 는 수집 대상 플레이어 본인의 결과(경기 목록 항목).
     * game 행은 다른 플레이어의 수집으로 이미 있으면 그대로 재사용한다(갱신하지 않는다).
     * 참가자 수는 matchSize 로 채운다(샘플 20건에서 경기 상세의 참가자 수와 일치).
     */
    @Transactional
    public void saveGame(Player player, JsonNode listEntry) {
        long gameId = listEntry.path("gameId").longValue();
        Game game = games.findByGameId(gameId).orElseGet(() -> games.save(newGame(gameId, listEntry)));
        gamePlayers.save(new GamePlayer(game, player,
                (short) listEntry.path("gameRank").intValue(),
                listEntry.path("victory").intValue() == 1,
                listEntry.path("characterNum").intValue(),
                listEntry.path("teamNumber").intValue(),
                listEntry.path("playerKill").intValue(),
                listEntry.path("playerAssistant").intValue(),
                listEntry.path("playerDeaths").intValue(),
                listEntry.path("mmrGainInGame").intValue()));
    }

    private Game newGame(long gameId, JsonNode listEntry) {
        return new Game(
                gameId,
                listEntry.path("seasonId").intValue(),
                listEntry.path("matchingMode").intValue(),
                listEntry.path("matchingTeamMode").intValue(),
                listEntry.path("versionMajor").intValue(),
                listEntry.path("versionMinor").intValue(),
                OffsetDateTime.parse(listEntry.path("startDtm").stringValue(), ER_TIME).toInstant(),
                listEntry.path("matchSize").intValue(),
                Instant.now(clock));
    }
}
