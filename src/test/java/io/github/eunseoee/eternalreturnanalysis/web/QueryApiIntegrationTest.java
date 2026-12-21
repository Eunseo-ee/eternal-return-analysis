package io.github.eunseoee.eternalreturnanalysis.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 전적 조회/캐릭터 통계 API 를 실제 PostgreSQL + Flyway 로 검증한다. */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class QueryApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private static final JsonMapper M = JsonMapper.builder().build();

    @BeforeEach
    void cleanTables() {
        jdbc.execute("truncate table game_player, game, player restart identity cascade");
    }

    // ---- 전적 조회 ----

    @Test
    void sorts_by_started_at_desc_then_game_id_desc_and_splits_pages_without_overlap() throws Exception {
        long p = player("tester");
        long other = player("other");
        // characterNum 을 경기 식별용으로 쓴다. 삽입 순서는 기대 순서와 다르게 섞는다.
        played(p, game(30, "2026-12-02T00:00:00Z", 3, 3), 1, 3);  // 동률 3건 중 game_id 가장 큼
        played(p, game(10, "2026-12-01T00:00:00Z", 3, 3), 2, 1);  // 가장 오래됨
        played(p, game(20, "2026-12-02T00:00:00Z", 3, 3), 3, 2);
        played(p, game(40, "2026-12-03T00:00:00Z", 2, 3), 4, 4);  // 가장 최신
        played(p, game(25, "2026-12-02T00:00:00Z", 3, 3), 5, 5);
        played(other, game(50, "2026-12-04T00:00:00Z", 3, 3), 99, 1); // 남의 경기는 안 나온다

        assertThat(characterNums("/api/players/tester/matches?page=0&size=2")).containsExactly(4, 1);
        assertThat(characterNums("/api/players/tester/matches?page=1&size=2")).containsExactly(5, 3);
        assertThat(characterNums("/api/players/tester/matches?page=2&size=2")).containsExactly(2);
        assertThat(characterNums("/api/players/tester/matches?page=3&size=2")).isEmpty();

        mvc.perform(get("/api/players/tester/matches?page=3&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void default_size_is_20_max_is_50_and_response_has_only_screen_fields() throws Exception {
        long p = player("tester");
        for (int i = 1; i <= 51; i++) {
            played(p, game(i, "2026-12-01T00:00:00Z", 3, 3), i, 1);
        }

        assertThat(characterNums("/api/players/tester/matches")).hasSize(20).startsWith(51, 50);
        assertThat(characterNums("/api/players/tester/matches?size=50")).hasSize(50);
        assertThat(characterNums("/api/players/tester/matches?page=1&size=50")).containsExactly(1);

        JsonNode body = body("/api/players/tester/matches?size=1");
        assertThat(body.propertyNames())
                .containsExactlyInAnyOrder("page", "size", "totalElements", "totalPages", "matches");
        assertThat(body.path("matches").get(0).propertyNames()).containsExactlyInAnyOrder(
                "startedAt", "matchingMode", "matchingTeamMode", "characterNum", "rank", "victory",
                "kills", "deaths", "assists", "mmrGain");
        assertThat(body.path("matches").get(0).path("startedAt").stringValue()).isEqualTo("2026-12-01T00:00:00Z");
    }

    @Test
    void unknown_nickname_is_404() throws Exception {
        mvc.perform(get("/api/players/nobody/matches"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("PLAYER_NOT_FOUND"));
    }

    @ParameterizedTest
    @CsvSource({"size=0", "size=51", "size=-1", "size=abc", "page=-1", "page=abc", "page=2147483648"})
    void invalid_page_or_size_is_400(String query) throws Exception {
        player("tester");
        mvc.perform(get("/api/players/tester/matches?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    @Test
    void largest_page_number_is_an_empty_page_not_an_error() throws Exception {
        player("tester");
        assertThat(characterNums("/api/players/tester/matches?page=2147483647&size=50")).isEmpty();
    }

    // ---- 캐릭터 통계 ----

    /**
     * 손 계산 (랭크 스쿼드, 전체 6행):
     *   캐릭터 7: 순위 1, 1, 4    → 3판, 승률 2/3, 평균 2.0, 픽률 3/6
     *   캐릭터 3: 순위 2, 3       → 2판, 승률 0,   평균 2.5, 픽률 2/6
     *   캐릭터 9: 순위 1          → 1판, 승률 1,   평균 1.0, 픽률 1/6
     * 일반(2/3) 1행과 랭크 다른 팀 모드(3/1) 1행은 위 집계에 섞이면 안 된다.
     */
    @Test
    void character_stats_match_hand_calculation_and_do_not_mix_modes() throws Exception {
        long p = player("tester");
        long q = player("other");
        long g1 = game(1, "2026-12-01T00:00:00Z", 3, 3);
        played(p, g1, 7, 1);
        played(q, g1, 3, 2);   // 같은 경기의 다른 플레이어도 1행으로 센다
        played(p, game(2, "2026-12-01T01:00:00Z", 3, 3), 7, 1);
        played(p, game(3, "2026-12-01T02:00:00Z", 3, 3), 7, 4);
        played(p, game(4, "2026-12-01T03:00:00Z", 3, 3), 3, 3);
        played(p, game(5, "2026-12-01T04:00:00Z", 3, 3), 9, 1);
        played(p, game(6, "2026-12-01T05:00:00Z", 2, 3), 7, 5);
        played(p, game(7, "2026-12-01T06:00:00Z", 3, 1), 7, 18);

        JsonNode body = body("/api/stats/characters");

        assertThat(body.path("matchingMode").intValue()).isEqualTo(3);
        assertThat(body.path("matchingTeamMode").intValue()).isEqualTo(3);
        assertThat(body.path("sampleSize").longValue()).isEqualTo(6);
        assertThat(body.path("characters")).hasSize(3);
        assertEntry(body.path("characters").get(0), 7, 3, 2.0 / 3, 2.0, 3.0 / 6);
        assertEntry(body.path("characters").get(1), 3, 2, 0.0, 2.5, 2.0 / 6);
        assertEntry(body.path("characters").get(2), 9, 1, 1.0, 1.0, 1.0 / 6);

        JsonNode normal = body("/api/stats/characters?matchingMode=2");
        assertThat(normal.path("sampleSize").longValue()).isEqualTo(1);
        assertEntry(normal.path("characters").get(0), 7, 1, 0.0, 5.0, 1.0);
    }

    @Test
    void character_stats_with_no_rows_returns_zero_sample_and_empty_list() throws Exception {
        mvc.perform(get("/api/stats/characters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sampleSize").value(0))
                .andExpect(jsonPath("$.characters").isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"matchingMode=0", "matchingMode=abc", "matchingTeamMode=-1"})
    void invalid_mode_is_400(String query) throws Exception {
        mvc.perform(get("/api/stats/characters?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    // ---- helpers ----

    private static void assertEntry(JsonNode e, int characterNum, long games, double winRate, double avgRank,
                                    double pickRate) {
        assertThat(e.path("characterNum").intValue()).isEqualTo(characterNum);
        assertThat(e.path("games").longValue()).isEqualTo(games);
        assertThat(e.path("winRate").doubleValue()).isCloseTo(winRate, within(1e-9));
        assertThat(e.path("averageRank").doubleValue()).isCloseTo(avgRank, within(1e-9));
        assertThat(e.path("pickRate").doubleValue()).isCloseTo(pickRate, within(1e-9));
    }

    private JsonNode body(String url) throws Exception {
        return M.readTree(mvc.perform(get(url)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private List<Integer> characterNums(String url) throws Exception {
        List<Integer> result = new ArrayList<>();
        for (JsonNode match : body(url).path("matches")) result.add(match.path("characterNum").intValue());
        return result;
    }

    private long player(String nickname) {
        return jdbc.queryForObject("insert into player (nickname) values (?) returning id", Long.class, nickname);
    }

    private long game(long gameId, String startedAt, int matchingMode, int teamMode) {
        return jdbc.queryForObject("""
                insert into game (game_id, season_id, matching_mode, matching_team_mode, version_major,
                                  version_minor, started_at, participant_count, collected_at)
                values (?, 0, ?, ?, 1, 0, ?, 24, now()) returning id""",
                Long.class, gameId, matchingMode, teamMode, OffsetDateTime.parse(startedAt));
    }

    private void played(long playerPk, long gamePk, int characterNum, int rank) {
        jdbc.update("""
                insert into game_player (game_pk, player_pk, game_rank, victory, character_num, team_number,
                                         player_kill, player_assist, player_deaths, mmr_gain)
                values (?, ?, ?, ?, ?, 1, 0, 0, 0, 0)""", gamePk, playerPk, rank, rank == 1, characterNum);
    }
}
