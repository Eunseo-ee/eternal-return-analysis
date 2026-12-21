package io.github.eunseoee.eternalreturnanalysis.web;

import io.github.eunseoee.eternalreturnanalysis.query.CharacterStats;
import io.github.eunseoee.eternalreturnanalysis.query.CharacterStatsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stats")
public class StatsController {
    private final CharacterStatsService service;

    public StatsController(CharacterStatsService service) { this.service = service; }

    /** 기본값 3/3 = 랭크/스쿼드. 적용한 값은 응답에 그대로 담는다. */
    @GetMapping("/characters")
    public CharacterStats characters(@RequestParam(defaultValue = "3") int matchingMode,
                                     @RequestParam(defaultValue = "3") int matchingTeamMode) {
        if (matchingMode < 1) throw new InvalidParameterException("matchingMode must be 1 or greater");
        if (matchingTeamMode < 1) throw new InvalidParameterException("matchingTeamMode must be 1 or greater");
        return service.aggregate(matchingMode, matchingTeamMode);
    }
}
