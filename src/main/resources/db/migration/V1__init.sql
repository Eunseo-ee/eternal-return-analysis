-- player: API userId 는 조회할 때마다 바뀌는 임시값(실측)이라 기본키도, 같은 사람 식별자도 아니다.
--         마지막으로 받은 값을 덮어써 둔다. 같은 사람 식별은 현재 닉네임으로 한다. 닉네임은 현재 값만(이력 없음).
CREATE TABLE player (
    id                BIGSERIAL PRIMARY KEY,
    er_user_id        VARCHAR(255) NOT NULL,
    nickname          VARCHAR(64)  NOT NULL,
    last_collected_at TIMESTAMPTZ,
    CONSTRAINT uq_player_er_user_id UNIQUE (er_user_id)
);

-- 닉네임으로 player 를 찾는다(수집 시마다 조회). 유니크로 하지 않는 이유: 개명 후 옛 행이 남은 상태에서
-- 다른 사람이 옛 닉네임을 쓰면 유니크 위반으로 수집이 막힌다. 중복 방지(락/upsert)는 2차 범위.
CREATE INDEX idx_player_nickname ON player (nickname);

-- game: 경기 단위 최소 필드만. 원본 응답은 저장하지 않는다.
CREATE TABLE game (
    id                 BIGSERIAL PRIMARY KEY,
    game_id            BIGINT      NOT NULL,
    season_id          INT         NOT NULL,
    matching_mode      INT         NOT NULL,
    matching_team_mode INT         NOT NULL,
    version_major      INT         NOT NULL,
    version_minor      INT         NOT NULL,
    started_at         TIMESTAMPTZ NOT NULL,
    participant_count  INT         NOT NULL,
    collected_at       TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_game_game_id UNIQUE (game_id)
);

-- game_player: 닉네임 컬럼 없음(player 참조). 통계(승률/평균 순위/픽률)용 최소 결과 필드만.
CREATE TABLE game_player (
    id             BIGSERIAL PRIMARY KEY,
    game_pk        BIGINT   NOT NULL REFERENCES game (id),
    player_pk      BIGINT   NOT NULL REFERENCES player (id),
    game_rank      SMALLINT NOT NULL,
    victory        BOOLEAN  NOT NULL,
    character_num  INT      NOT NULL,
    team_number    INT      NOT NULL,
    player_kill    INT      NOT NULL,
    player_assist  INT      NOT NULL,
    player_deaths  INT      NOT NULL,
    mmr_gain       INT      NOT NULL,
    CONSTRAINT uq_game_player UNIQUE (game_pk, player_pk)
);

-- 유니크 (game_pk, player_pk) 가 game_pk 선두 조회를 커버한다. 플레이어별 집계/조회용으로 player_pk 만 추가.
CREATE INDEX idx_game_player_player ON game_player (player_pk);
