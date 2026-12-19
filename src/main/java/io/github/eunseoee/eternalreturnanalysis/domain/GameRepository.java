package io.github.eunseoee.eternalreturnanalysis.domain;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GameRepository extends JpaRepository<Game, Long> {
    boolean existsByGameId(long gameId);
}
