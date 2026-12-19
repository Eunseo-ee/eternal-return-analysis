package io.github.eunseoee.eternalreturnanalysis.web;

import io.github.eunseoee.eternalreturnanalysis.collect.CollectResult;
import io.github.eunseoee.eternalreturnanalysis.collect.CollectService;
import org.springframework.web.bind.annotation.*;

/** 확인용 엔드포인트. 저장한 경기 데이터를 내려주지 않고 건수만 반환한다. */
@RestController
@RequestMapping("/api/players")
public class CollectController {
    private final CollectService service;

    public CollectController(CollectService service) { this.service = service; }

    @PostMapping("/{nickname}/collect")
    public CollectResult collect(@PathVariable String nickname) {
        return service.collect(nickname);
    }
}
