import { ApiError, errorText, MatchPage } from "@/lib/api";
import { character, mode } from "./format";
import type { Load } from "./useLoad";

type Props = Load<MatchPage> & {
  onPage: (page: number) => void;
  hideEmpty?: boolean; // 없는 닉네임이면 "전적 갱신" 안내가 맞지 않아 숨긴다
};

export default function Matches({ loading, data, error, onPage, hideEmpty }: Props) {
  if (loading) return <p>불러오는 중…</p>;
  const notStored = error instanceof ApiError && error.notFound;
  if (error && !notStored) return <p className="error">{errorText(error)}</p>;
  if (!data || data.totalElements === 0) {
    if (hideEmpty) return null;
    return <p>저장된 기록이 없습니다. &quot;전적 갱신&quot;을 눌러 수집하세요.</p>;
  }

  return (
    <>
      <table>
        <thead>
          <tr><th>시작 시각</th><th>모드</th><th>캐릭터</th><th>순위</th><th>승리</th><th>K / D / A</th><th>MMR</th></tr>
        </thead>
        <tbody>
          {data.matches.map((m, i) => (
            <tr key={`${m.startedAt}-${i}`}>
              <td>{new Date(m.startedAt).toLocaleString("ko-KR")}</td>
              <td>{mode(m.matchingMode, m.matchingTeamMode)}</td>
              <td>{character(m.characterNum)}</td>
              <td>{m.rank}</td>
              <td>{m.victory ? "승" : "-"}</td>
              <td>{m.kills} / {m.deaths} / {m.assists}</td>
              <td>{m.mmrGain > 0 ? `+${m.mmrGain}` : m.mmrGain}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <div className="row">
        <button onClick={() => onPage(data.page - 1)} disabled={data.page === 0}>이전</button>
        <span>{data.page + 1} / {data.totalPages} 페이지 (총 {data.totalElements}판)</span>
        <button onClick={() => onPage(data.page + 1)} disabled={data.page + 1 >= data.totalPages}>다음</button>
      </div>
    </>
  );
}
