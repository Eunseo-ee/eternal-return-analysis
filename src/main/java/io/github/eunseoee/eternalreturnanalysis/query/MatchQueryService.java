package io.github.eunseoee.eternalreturnanalysis.query;

import io.github.eunseoee.eternalreturnanalysis.domain.Player;
import io.github.eunseoee.eternalreturnanalysis.domain.PlayerRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 저장된 전적 조회. DB 만 읽는다. 페이지 크기와 무관하게 쿼리는 3번(player, count, page)이다. */
@Service
public class MatchQueryService {

    private static final String COUNT_SQL = "SELECT count(*) FROM game_player WHERE player_pk = :playerPk";

    // 최신 경기순. started_at 이 같으면 game_id(유니크)로 순서를 고정한다.
    private static final String PAGE_SQL = """
            SELECT g.started_at, g.matching_mode, g.matching_team_mode, gp.character_num, gp.game_rank,
                   gp.victory, gp.player_kill, gp.player_deaths, gp.player_assist, gp.mmr_gain
              FROM game_player gp
              JOIN game g ON g.id = gp.game_pk
             WHERE gp.player_pk = :playerPk
             ORDER BY g.started_at DESC, g.game_id DESC
             LIMIT :limit OFFSET :offset
            """;

    private final PlayerRepository players;
    private final JdbcClient jdbc;

    public MatchQueryService(PlayerRepository players, JdbcClient jdbc) {
        this.players = players;
        this.jdbc = jdbc;
    }

    /** @param page 0 이상, @param size 1 이상 (범위 검증은 호출자 책임) */
    @Transactional(readOnly = true)
    public MatchPage findMatches(String nickname, int page, int size) {
        // 수집(CollectStore.savePlayer)과 같은 규칙으로 player 를 고른다.
        Player player = players.findFirstByNicknameOrderByIdAsc(nickname)
                .orElseThrow(PlayerNotFoundException::new);

        long total = jdbc.sql(COUNT_SQL).param("playerPk", player.getId()).query(Long.class).single();
        List<MatchPage.Match> matches = jdbc.sql(PAGE_SQL)
                .param("playerPk", player.getId())
                .param("limit", size)
                .param("offset", (long) page * size)
                .query((rs, i) -> new MatchPage.Match(
                        rs.getObject("started_at", OffsetDateTime.class).toInstant(),
                        rs.getInt("matching_mode"),
                        rs.getInt("matching_team_mode"),
                        rs.getInt("character_num"),
                        rs.getInt("game_rank"),
                        rs.getBoolean("victory"),
                        rs.getInt("player_kill"),
                        rs.getInt("player_deaths"),
                        rs.getInt("player_assist"),
                        rs.getInt("mmr_gain")))
                .list();
        return new MatchPage(page, size, total, (total + size - 1) / size, matches);
    }
}
