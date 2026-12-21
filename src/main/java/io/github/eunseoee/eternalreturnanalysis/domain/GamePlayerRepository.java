package io.github.eunseoee.eternalreturnanalysis.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GamePlayerRepository extends JpaRepository<GamePlayer, Long> {
    boolean existsByGame_GameIdAndPlayer_Id(long gameId, Long playerId);
}
