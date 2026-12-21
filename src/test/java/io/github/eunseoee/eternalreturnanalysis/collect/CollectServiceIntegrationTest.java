package io.github.eunseoee.eternalreturnanalysis.collect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.eunseoee.eternalreturnanalysis.client.ErApiClient;
import io.github.eunseoee.eternalreturnanalysis.client.ErNotFoundException;
import io.github.eunseoee.eternalreturnanalysis.config.CollectProperties;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

/** 수집 흐름(CollectService + CollectStore)을 더미 API 응답과 실제 PostgreSQL 로 검증한다. */
@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED) // 서비스처럼 호출마다 실제 커밋
@Import({CollectStore.class, CollectServiceIntegrationTest.TestClock.class})
class CollectServiceIntegrationTest {

    @TestConfiguration
    static class TestClock {
        @Bean Clock clock() { return Clock.systemUTC(); }
    }

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private static final JsonMapper M = JsonMapper.builder().build();
    private static final long SHARED = 5001;

    @Autowired CollectStore store;
    @Autowired JdbcTemplate jdbc;

    private final ErApiClient api = mock(ErApiClient.class);

    @BeforeEach
    void cleanTables() {
        jdbc.execute("truncate table game_player, game, player restart identity cascade");
    }

    @Test
    void second_player_of_a_stored_game_gets_own_row_and_game_row_is_reused() {
        givenRecentGames("dummyA", SHARED);
        givenRecentGames("dummyB", SHARED, 5002);

        collect("dummyA");
        CollectResult b = collect("dummyB");

        assertThat(rowsOf("dummyB")).isEqualTo(2);
        assertThat(rowsOf("dummyA")).isEqualTo(1);
        assertThat(count("select count(*) from game where game_id = " + SHARED)).isEqualTo(1);
        assertThat(count("select count(*) from game")).isEqualTo(2);
        assertThat(b.savedGames()).isEqualTo(2);
        assertThat(b.skippedGames()).isZero();
    }

    @Test
    void collecting_the_same_player_again_adds_no_rows_and_counts_as_skipped() {
        givenRecentGames("dummyA", SHARED);
        givenRecentGames("dummyB", SHARED);
        collect("dummyA");
        collect("dummyB");

        CollectResult again = collect("dummyB");

        assertThat(again.savedGames()).isZero();
        assertThat(again.skippedGames()).isEqualTo(1);
        assertThat(count("select count(*) from game_player")).isEqualTo(2);
        assertThat(count("select count(*) from game")).isEqualTo(1);
    }

    @Test
    void known_nickname_with_no_games_is_an_empty_result_not_an_unknown_nickname() {
        when(api.findUserByNickname("dummyA")).thenReturn(new ErApiClient.UserRef("dummy-id", "dummyA"));
        when(api.getUserGames("dummy-id", null)).thenThrow(new ErNotFoundException());

        CollectResult result = collect("dummyA");

        assertThat(result).isEqualTo(new CollectResult(0, 0, 2));
    }

    @Test
    void not_found_on_a_later_page_ends_collection_and_keeps_saved_games() {
        givenRecentGames("dummyA", SHARED);
        String page = api.getUserGames("dummy-id-dummyA", null).toString();
        when(api.getUserGames("dummy-id-dummyA", null))
                .thenReturn(M.readTree(page.substring(0, page.length() - 1) + ",\"next\":\"n1\"}"));
        when(api.getUserGames("dummy-id-dummyA", "n1")).thenThrow(new ErNotFoundException());

        CollectResult result = collect("dummyA");

        assertThat(result).isEqualTo(new CollectResult(1, 0, 3));
        assertThat(rowsOf("dummyA")).isEqualTo(1);
    }

    @Test
    void unknown_nickname_still_throws_not_found() {
        when(api.findUserByNickname("nobody")).thenThrow(new ErNotFoundException());

        assertThatThrownBy(() -> collect("nobody")).isInstanceOf(ErNotFoundException.class);
    }

    private CollectResult collect(String nickname) {
        return new CollectService(api, store, new CollectProperties(20)).collect(nickname);
    }

    private void givenRecentGames(String nickname, long... gameIds) {
        String userId = "dummy-id-" + nickname;
        String entries = Arrays.stream(gameIds).mapToObj("""
                {"gameId":%d,"seasonId":0,"matchingMode":3,"matchingTeamMode":3,"versionMajor":1,"versionMinor":0,
                 "startDtm":"2026-12-01T12:00:00.000+0900","matchSize":24,"gameRank":2,"victory":0,"characterNum":1,
                 "teamNumber":1,"playerKill":0,"playerAssistant":0,"playerDeaths":0,"mmrGainInGame":0}"""::formatted)
                .collect(Collectors.joining(","));
        when(api.findUserByNickname(nickname)).thenReturn(new ErApiClient.UserRef(userId, nickname));
        when(api.getUserGames(userId, null)).thenReturn(M.readTree("{\"userGames\":[" + entries + "]}"));
    }

    private int rowsOf(String nickname) {
        return count("select count(*) from game_player gp join player p on p.id = gp.player_pk "
                + "where p.nickname = '" + nickname + "'");
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}
