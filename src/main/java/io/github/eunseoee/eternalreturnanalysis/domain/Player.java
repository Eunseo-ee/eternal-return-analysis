package io.github.eunseoee.eternalreturnanalysis.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "player")
public class Player {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String nickname;
    @Column(name = "last_collected_at")
    private Instant lastCollectedAt;

    protected Player() {}
    public Player(String nickname) { this.nickname = nickname; }

    public Long getId() { return id; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public Instant getLastCollectedAt() { return lastCollectedAt; }
    public void setLastCollectedAt(Instant t) { this.lastCollectedAt = t; }
}
