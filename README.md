# eternal-return-analysis

## 수집 API

`POST /api/players/{nickname}/collect` 응답의 건수는 **요청한 플레이어 기준**이다.

| 필드 | 의미 |
|---|---|
| `savedGames` | 이번 호출에서 이 플레이어의 결과를 새로 저장한 경기 수. 다른 플레이어의 수집으로 경기가 이미 있었어도 센다. |
| `skippedGames` | 이 플레이어의 결과가 이미 저장돼 있어 건너뛴 경기 수. |
| `apiCalls` | 외부 API 호출 수. |
