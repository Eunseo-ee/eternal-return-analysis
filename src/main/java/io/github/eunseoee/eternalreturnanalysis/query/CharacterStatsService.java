package io.github.eunseoee.eternalreturnanalysis.query;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** 캐릭터 통계를 SQL 한 번으로 집계한다. 순위의 의미가 모드마다 달라 모드를 섞지 않는다. */
@Service
public class CharacterStatsService {

    // sum(count(*)) OVER () = 필터를 통과한 전체 행 수. 행이 없으면 결과도 0행이라 0으로 나누지 않는다.
    private static final String SQL = """
            SELECT gp.character_num,
                   count(*) AS games,
                   (count(*) FILTER (WHERE gp.game_rank = 1))::float8 / count(*) AS win_rate,
                   avg(gp.game_rank)::float8 AS average_rank,
                   count(*)::float8 / sum(count(*)) OVER () AS pick_rate,
                   (sum(count(*)) OVER ())::bigint AS sample_size
              FROM game_player gp
              JOIN game g ON g.id = gp.game_pk
             WHERE g.matching_mode = :matchingMode
               AND g.matching_team_mode = :matchingTeamMode
             GROUP BY gp.character_num
             ORDER BY games DESC, gp.character_num
            """;

    private record Row(CharacterStats.Entry entry, long sampleSize) {
    }

    private final JdbcClient jdbc;

    public CharacterStatsService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public CharacterStats aggregate(int matchingMode, int matchingTeamMode) {
        List<Row> rows = jdbc.sql(SQL)
                .param("matchingMode", matchingMode)
                .param("matchingTeamMode", matchingTeamMode)
                .query((rs, i) -> new Row(new CharacterStats.Entry(
                        rs.getInt("character_num"),
                        rs.getLong("games"),
                        rs.getDouble("win_rate"),
                        rs.getDouble("average_rank"),
                        rs.getDouble("pick_rate")), rs.getLong("sample_size")))
                .list();
        long sampleSize = rows.isEmpty() ? 0 : rows.getFirst().sampleSize();
        return new CharacterStats(matchingMode, matchingTeamMode, sampleSize,
                rows.stream().map(Row::entry).toList());
    }
}
