package io.github.eunseoee.eternalreturnanalysis.web;

import io.github.eunseoee.eternalreturnanalysis.query.MatchPage;
import io.github.eunseoee.eternalreturnanalysis.query.MatchQueryService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/players")
public class MatchController {
    private static final int MAX_SIZE = 50;

    private final MatchQueryService service;

    public MatchController(MatchQueryService service) { this.service = service; }

    @GetMapping("/{nickname}/matches")
    public MatchPage matches(@PathVariable String nickname,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size) {
        if (page < 0) throw new InvalidParameterException("page must be 0 or greater");
        if (size < 1 || size > MAX_SIZE) throw new InvalidParameterException("size must be between 1 and " + MAX_SIZE);
        return service.findMatches(nickname, page, size);
    }
}
