import { CharacterStats, errorText } from "@/lib/api";
import { character, mode, percent } from "./format";
import type { Load } from "./useLoad";

export default function Stats({ loading, data, error }: Load<CharacterStats>) {
  return (
    <section>
      <h2>캐릭터 통계{data && ` (${mode(data.matchingMode, data.matchingTeamMode)})`}</h2>
      <p className="note">수집된 플레이어 기준이며 게임 전체 통계가 아닙니다.</p>
      {loading ? (
        <p>불러오는 중…</p>
      ) : !data ? (
        <p className="error">{errorText(error)}</p>
      ) : data.sampleSize === 0 ? (
        <p>저장된 기록이 없습니다.</p>
      ) : (
        <>
          <p>전체 표본: {data.sampleSize}판</p>
          <table>
            <thead>
              <tr><th>캐릭터</th><th>판수(표본 수)</th><th>승률</th><th>평균 순위</th><th>픽률</th></tr>
            </thead>
            <tbody>
              {data.characters.map((c) => (
                <tr key={c.characterNum}>
                  <td>{character(c.characterNum)}</td>
                  <td>{c.games}</td>
                  <td>{percent(c.winRate)}</td>
                  <td>{c.averageRank.toFixed(2)}</td>
                  <td>{percent(c.pickRate)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </>
      )}
    </section>
  );
}
