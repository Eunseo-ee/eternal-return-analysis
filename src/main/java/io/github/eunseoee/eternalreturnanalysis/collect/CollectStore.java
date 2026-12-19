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
     * userId 는 조회마다 바뀌는 임시값이라 "같은 사람" 판별에 쓸 수 없다(실측).
     * 그래서 현재 닉네임으로 찾고, 있으면 임시 userId 만 최신 값으로 덮어쓴다. 없으면 새로 만든다.
     * 한계: 개명하면 새 player 로 취급된다(닉네임 이력을 저장하지 않는 원칙의 결과).
     */
    @Transactional
    public Player savePlayer(String erUserId, String currentNickname) {
        Player p = players.findFirstByNicknameOrderByIdAsc(currentNickname)
                .orElseGet(() -> new Player(erUserId, currentNickname));
        p.setErUserId(erUserId);
        return players.save(p);
    }

    @Transactional
    public void markCollected(Long playerId) {
        players.findById(playerId).ifPresent(p -> p.setLastCollectedAt(Instant.now(clock)));
    }

    @Transactional(readOnly = true)
    public boolean isStored(long gameId) {
        return games.existsByGameId(gameId);
    }

    /**
     * 경기 1건 저장. listEntry 는 수집 대상 플레이어 본인의 결과(경기 목록 항목),
     * detail 은 경기 상세(참가자 수 산출에만 쓴다. 타 참가자는 userId 가 없어 player 와 연결할 수 없다).
     */
    @Transactional
    public void saveGame(Player player, JsonNode listEntry, JsonNode detail) {
        Instant now = Instant.now(clock);
        Game game = games.save(new Game(
                listEntry.path("gameId").longValue(),
                listEntry.path("seasonId").intValue(),
                listEntry.path("matchingMode").intValue(),
                listEntry.path("matchingTeamMode").intValue(),
                listEntry.path("versionMajor").intValue(),
                listEntry.path("versionMinor").intValue(),
                OffsetDateTime.parse(listEntry.path("startDtm").stringValue(), ER_TIME).toInstant(),
                detail.path("userGames").size(),
                now));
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
}
