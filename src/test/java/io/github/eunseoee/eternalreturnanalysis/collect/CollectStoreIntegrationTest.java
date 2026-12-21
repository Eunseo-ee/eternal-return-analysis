package io.github.eunseoee.eternalreturnanalysis.collect;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.eunseoee.eternalreturnanalysis.domain.*;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

/** 실제 PostgreSQL(Testcontainers) + Flyway 마이그레이션으로 저장 로직을 검증한다. */
@Testcontainers
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED) // 서비스처럼 호출마다 실제 커밋
@Import({CollectStore.class, CollectStoreIntegrationTest.TestClock.class})
class CollectStoreIntegrationTest {

    @org.springframework.boot.test.context.TestConfiguration
    static class TestClock {
        @org.springframework.context.annotation.Bean Clock clock() { return Clock.systemUTC(); }
    }

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired CollectStore store;
    @Autowired JdbcTemplate jdbc;

    @org.junit.jupiter.api.BeforeEach
    void cleanTables() {
        jdbc.execute("truncate table game_player, game, player restart identity cascade");
    }

    private static final JsonMapper M = JsonMapper.builder().build();

    private static tools.jackson.databind.JsonNode entry(long gameId, int matchSize) {
        return M.readTree("""
            {"gameId":%d,"seasonId":0,"matchingMode":3,"matchingTeamMode":3,"versionMajor":3,"versionMinor":0,
             "startDtm":"2026-12-17T17:25:21.021+0900","matchSize":%d,"gameRank":2,"victory":0,"characterNum":67,
             "teamNumber":8,"playerKill":1,"playerAssistant":7,"playerDeaths":5,"mmrGainInGame":-3}""".formatted(gameId, matchSize));
    }

    @Test
    void saves_player_game_and_game_player_with_participant_count_from_match_size() {
        Player p = store.savePlayer("SomeNick");

        assertThat(store.isStored(1001, p.getId())).isFalse();
        store.saveGame(p, entry(1001, 24));
        assertThat(store.isStored(1001, p.getId())).isTrue();

        assertThat(count("player")).isEqualTo(1);
        assertThat(count("game")).isEqualTo(1);
        assertThat(count("game_player")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select participant_count from game", Integer.class)).isEqualTo(24);
    }

    /**
     * 알려진 한계를 현재 동작 그대로 고정한다(docs/known-limitations.md).
     * 안정적인 식별자가 없어 같은 닉네임 행이 이미 있으면, 다른 사람이어도 그 행(id 가 가장 작은 행)에 붙는다.
     * 이 테스트가 깨지면 한계가 해결(또는 변경)된 것이므로 문서와 함께 갱신한다.
     */
    @Test
    void same_nickname_reuses_existing_player_row_even_if_it_is_a_different_person() {
        Player personA = store.savePlayer("ReusedNick");   // 사람 A 의 경기
        store.saveGame(personA, entry(2001, 21));

        // A 가 개명하고 사람 B 가 같은 닉네임을 쓴다고 가정: 코드는 이를 구분할 수 없다
        Player personB = store.savePlayer("ReusedNick");   // 사람 B 의 경기
        store.saveGame(personB, entry(2002, 24));

        assertThat(personB.getId()).isEqualTo(personA.getId());
        assertThat(count("player")).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "select count(distinct player_pk) from game_player", Integer.class)).isEqualTo(1);
        assertThat(count("game_player")).isEqualTo(2); // 서로 다른 사람의 경기 2건이 한 player 에 섞였다
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
