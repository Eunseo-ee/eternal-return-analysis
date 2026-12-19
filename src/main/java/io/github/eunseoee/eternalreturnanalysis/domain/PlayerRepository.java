package io.github.eunseoee.eternalreturnanalysis.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    Optional<Player> findFirstByNicknameOrderByIdAsc(String nickname);
}
