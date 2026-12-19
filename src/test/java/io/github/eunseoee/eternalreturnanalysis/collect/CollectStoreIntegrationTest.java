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

    private static final JsonMapper M = JsonMapper.builder().build();

    @Test
    void saves_rows_and_reuses_player_when_temporary_user_id_changes() {
        Player p = store.savePlayer("user-token-1", "SomeNick");
        Player again = store.savePlayer("user-token-2", "SomeNick"); // 같은 사람, 임시 userId 만 다름
        assertThat(again.getId()).isEqualTo(p.getId());

        var entry = M.readTree("""
            {"gameId":1001,"seasonId":0,"matchingMode":3,"matchingTeamMode":3,"versionMajor":3,"versionMinor":0,
             "startDtm":"2026-12-17T17:25:21.021+0900","gameRank":2,"victory":0,"characterNum":67,"teamNumber":8,
             "playerKill":1,"playerAssistant":7,"playerDeaths":5,"mmrGainInGame":-3}""");
        var detail = M.readTree("{\"userGames\":[{},{},{}]}");

        assertThat(store.isStored(1001)).isFalse();
        store.saveGame(again, entry, detail);
        assertThat(store.isStored(1001)).isTrue();

        assertThat(count("player")).isEqualTo(1);
        assertThat(count("game")).isEqualTo(1);
        assertThat(count("game_player")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select nickname from player", String.class)).isEqualTo("SomeNick");
        assertThat(jdbc.queryForObject("select er_user_id from player", String.class)).isEqualTo("user-token-2");
        assertThat(jdbc.queryForObject("select participant_count from game", Integer.class)).isEqualTo(3);
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
