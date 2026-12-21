package io.github.eunseoee.eternalreturnanalysis.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameRepository extends JpaRepository<Game, Long> {
    Optional<Game> findByGameId(long gameId);
}
