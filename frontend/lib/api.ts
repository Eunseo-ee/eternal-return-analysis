// 백엔드 응답 형식. 원본: MatchPage.java, CharacterStats.java, CollectResult.java, ApiExceptionHandler.java

export type Match = {
  startedAt: string;
  matchingMode: number;
  matchingTeamMode: number;
  characterNum: number;
  rank: number;
  victory: boolean;
  kills: number;
  deaths: number;
  assists: number;
  mmrGain: number;
};

export type MatchPage = {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  matches: Match[];
};

export type CharacterStats = {
  matchingMode: number;
  matchingTeamMode: number;
  sampleSize: number;
  characters: { characterNum: number; games: number; winRate: number; averageRank: number; pickRate: number }[];
};

export type CollectResult = { savedGames: number; skippedGames: number; apiCalls: number };

export class ApiError extends Error {
  constructor(
    readonly status: number, // 0 = 응답을 받지 못함
    readonly code?: string,
    readonly progress?: CollectResult, // 수집이 중간에 중단됐을 때
  ) {
    super(code ?? `HTTP ${status}`);
  }

  // 백엔드가 낸 404 만 "없음"으로 본다. 경로가 틀린 404 는 오류다.
  get notFound() {
    return this.code === "PLAYER_NOT_FOUND";
  }
}

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  let res: Response;
  try {
    res = await fetch(url, { cache: "no-store", ...init });
  } catch (e) {
    if (init?.signal?.aborted) throw e;
    throw new ApiError(0);
  }
  // 백엔드가 꺼져 있으면 프록시가 JSON 이 아닌 500 을 낸다.
  const body = await res.json().catch(() => null);
  if (!res.ok) throw new ApiError(res.status, body?.error, body?.progress);
  if (body === null) throw new ApiError(res.status);
  return body as T;
}

const player = (nickname: string) => `/api/players/${encodeURIComponent(nickname)}`;

export const getMatches = (nickname: string, page: number, signal: AbortSignal) =>
  request<MatchPage>(`${player(nickname)}/matches?page=${page}&size=10`, { signal });

export const getCharacterStats = (signal: AbortSignal) =>
  request<CharacterStats>("/api/stats/characters", { signal });

export const collect = (nickname: string) =>
  request<CollectResult>(`${player(nickname)}/collect`, { method: "POST" });

export function errorText(e: unknown): string {
  if (!(e instanceof ApiError)) return "알 수 없는 오류가 발생했습니다.";
  switch (e.code) {
    case "UPSTREAM_RATE_LIMITED":
      return "외부 API 호출 한도를 넘었습니다. 잠시 후 다시 시도하세요.";
    case "UPSTREAM_GATEWAY_BLOCKED":
      return "외부 API 가 요청을 거부했습니다. 백엔드의 API 키 설정을 확인하세요.";
    case "UPSTREAM_FAILURE":
      return "외부 API 오류로 수집하지 못했습니다.";
    default:
      return e.status === 0
        ? "서버에 연결하지 못했습니다."
        : `서버 오류입니다(HTTP ${e.status}). 백엔드가 실행 중인지 확인하세요.`;
  }
}
