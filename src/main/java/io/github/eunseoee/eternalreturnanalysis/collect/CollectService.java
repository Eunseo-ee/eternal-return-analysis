package io.github.eunseoee.eternalreturnanalysis.collect;

import io.github.eunseoee.eternalreturnanalysis.client.ErApiClient;
import io.github.eunseoee.eternalreturnanalysis.client.ErApiException;
import io.github.eunseoee.eternalreturnanalysis.client.ErNotFoundException;
import io.github.eunseoee.eternalreturnanalysis.config.CollectProperties;
import io.github.eunseoee.eternalreturnanalysis.domain.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

/**
 * 닉네임 → 최근 경기 수집(동기, 단일 스레드). 컨트롤러/HTTP 를 모른다.
 * 이후 큐 워커가 같은 collect() 를 그대로 호출할 수 있다.
 */
@Service
public class CollectService {
    private static final Logger log = LoggerFactory.getLogger(CollectService.class);

    private final ErApiClient api;
    private final CollectStore store;
    private final CollectProperties props;

    public CollectService(ErApiClient api, CollectStore store, CollectProperties props) {
        this.api = api; this.store = store; this.props = props;
    }

    /** @throws ErNotFoundException 닉네임이 없을 때(호출 1회 소비 후). 그 외 API 실패는 CollectAbortedException. */
    public CollectResult collect(String nickname) {
        int calls = 0, saved = 0, skipped = 0, examined = 0;
        try {
            calls++;
            ErApiClient.UserRef user = api.findUserByNickname(nickname);
            Player player = store.savePlayer(user.nickname());

            String next = null;
            while (examined < props.maxGames()) {
                calls++;
                JsonNode page;
                try {
                    page = api.getUserGames(user.userId(), next);
                } catch (ErNotFoundException e) {
                    break; // 닉네임은 확인됐다. 여기서의 404 는 "없는 닉네임"이 아니라 더 가져올 경기가 없다는 뜻으로 본다.
                }
                JsonNode entries = page.path("userGames");
                if (entries.isEmpty()) break;

                for (JsonNode entry : entries) {
                    if (examined >= props.maxGames()) break;
                    examined++;
                    long gameId = entry.path("gameId").longValue();
                    if (store.isStored(gameId, player.getId())) { skipped++; continue; }
                    store.saveGame(player, entry);
                    saved++;
                }
                next = page.path("next").isMissingNode() || page.path("next").isNull()
                        ? null : page.path("next").asString();
                if (next == null || next.isEmpty()) break;
            }
            store.markCollected(player.getId());
            return new CollectResult(saved, skipped, calls);
        } catch (ErNotFoundException e) {
            throw e; // 닉네임 조회에서만 여기로 온다. 호출자가 404 로 매핑
        } catch (ErApiException e) {
            CollectResult partial = new CollectResult(saved, skipped, calls);
            log.warn("Collection aborted by {} (saved={}, skipped={}, apiCalls={})",
                    e.getClass().getSimpleName(), saved, skipped, calls);
            throw new CollectAbortedException(e, partial);
        }
    }
}
