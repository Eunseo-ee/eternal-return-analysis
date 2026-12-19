package io.github.eunseoee.eternalreturnanalysis.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "game")
public class Game {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "game_id", nullable = false)
    private long gameId;
    @Column(name = "season_id", nullable = false)
    private int seasonId;
    @Column(name = "matching_mode", nullable = false)
    private int matchingMode;
    @Column(name = "matching_team_mode", nullable = false)
    private int matchingTeamMode;
    @Column(name = "version_major", nullable = false)
    private int versionMajor;
    @Column(name = "version_minor", nullable = false)
    private int versionMinor;
    @Column(name = "started_at", nullable = false)
    private Instant startedAt;
    @Column(name = "participant_count", nullable = false)
    private int participantCount;
    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt;

    protected Game() {}
    public Game(long gameId, int seasonId, int matchingMode, int matchingTeamMode, int versionMajor,
                int versionMinor, Instant startedAt, int participantCount, Instant collectedAt) {
        this.gameId = gameId; this.seasonId = seasonId; this.matchingMode = matchingMode;
        this.matchingTeamMode = matchingTeamMode; this.versionMajor = versionMajor;
        this.versionMinor = versionMinor; this.startedAt = startedAt;
        this.participantCount = participantCount; this.collectedAt = collectedAt;
    }

    public Long getId() { return id; }
    public long getGameId() { return gameId; }
}
