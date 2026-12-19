-- API userId 는 조회마다 바뀌는 임시값이라 읽는 곳이 없고 유니크 제약도 의미가 없다. 컬럼과 제약을 제거한다.
-- userId 는 같은 수집 호출 안에서 응답으로 받은 값을 메모리로만 쓴다.
ALTER TABLE player DROP CONSTRAINT uq_player_er_user_id;
ALTER TABLE player DROP COLUMN er_user_id;
