package io.github.eunseoee.eternalreturnanalysis.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "game_player")
public class GamePlayer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_pk", nullable = false)
    private Game game;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_pk", nullable = false)
    private Player player;
    @Column(name = "game_rank", nullable = false)
    private short gameRank;
    @Column(nullable = false)
    private boolean victory;
    @Column(name = "character_num", nullable = false)
    private int characterNum;
    @Column(name = "team_number", nullable = false)
    private int teamNumber;
    @Column(name = "player_kill", nullable = false)
    private int playerKill;
    @Column(name = "player_assist", nullable = false)
    private int playerAssist;
    @Column(name = "player_deaths", nullable = false)
    private int playerDeaths;
    @Column(name = "mmr_gain", nullable = false)
    private int mmrGain;

    protected GamePlayer() {}
    public GamePlayer(Game game, Player player, short gameRank, boolean victory, int characterNum, int teamNumber,
                      int playerKill, int playerAssist, int playerDeaths, int mmrGain) {
        this.game = game; this.player = player; this.gameRank = gameRank; this.victory = victory;
        this.characterNum = characterNum; this.teamNumber = teamNumber; this.playerKill = playerKill;
        this.playerAssist = playerAssist; this.playerDeaths = playerDeaths; this.mmrGain = mmrGain;
    }
}
