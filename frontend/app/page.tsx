"use client";

import { FormEvent, useEffect, useState } from "react";
import { ApiError, collect, errorText, getCharacterStats, getMatches } from "@/lib/api";
import Matches from "./Matches";
import Stats from "./Stats";
import { useLoad } from "./useLoad";

type Notice = { error: boolean; text: string; unknownNickname?: boolean };

export default function Home() {
  const [input, setInput] = useState("");
  const [nickname, setNickname] = useState("");
  const [page, setPage] = useState(0);
  const [version, setVersion] = useState(0); // 올리면 전적·통계를 다시 읽는다
  const [collecting, setCollecting] = useState(false);
  const [notice, setNotice] = useState<Notice | null>(null);
  const [elapsed, setElapsed] = useState(0);

  const matches = useLoad(nickname ? (signal) => getMatches(nickname, page, signal) : null, [nickname, page, version]);
  const stats = useLoad(getCharacterStats, [version]);

  useEffect(() => {
    if (!collecting) return;
    setElapsed(0);
    const timer = setInterval(() => setElapsed((s) => s + 1), 1000);
    return () => clearInterval(timer);
  }, [collecting]);

  function search(e: FormEvent) {
    e.preventDefault();
    const next = input.trim();
    if (!next) return;
    setNickname(next);
    setPage(0);
    setNotice(null);
    setVersion((v) => v + 1);
  }

  async function refresh() {
    setCollecting(true);
    setNotice(null);
    try {
      const r = await collect(nickname);
      const text = r.savedGames + r.skippedGames === 0
        ? "갱신 완료: 가져올 최근 경기 기록이 없습니다."
        : `갱신 완료: 새로 저장 ${r.savedGames}판, 이미 저장됨 ${r.skippedGames}판`;
      setNotice({ error: false, text });
    } catch (e) {
      if (e instanceof ApiError && e.notFound) {
        setNotice({ error: true, text: "없는 닉네임입니다. 철자를 확인하세요.", unknownNickname: true });
      } else {
        const saved = e instanceof ApiError && e.progress ? ` (중단 전까지 ${e.progress.savedGames}판 저장)` : "";
        setNotice({ error: true, text: errorText(e) + saved });
      }
    } finally {
      // 실패해도 일부가 저장됐을 수 있어 항상 다시 읽는다.
      setPage(0);
      setVersion((v) => v + 1);
      setCollecting(false);
    }
  }

  return (
    <main>
      <h1>이터널 리턴 전적 분석</h1>
      <form onSubmit={search}>
        <input value={input} onChange={(e) => setInput(e.target.value)} placeholder="닉네임" aria-label="닉네임"
               disabled={collecting} />
        <button disabled={collecting || !input.trim()}>검색</button>
      </form>

      {nickname && (
        <section>
          <div className="row">
            <h2>{nickname}의 전적</h2>
            <button onClick={refresh} disabled={collecting}>{collecting ? "수집 중…" : "전적 갱신"}</button>
          </div>
          {collecting && <p role="status">최근 경기를 수집하고 있습니다… {elapsed}초</p>}
          {notice && <p className={notice.error ? "error" : undefined} role="status">{notice.text}</p>}
          <Matches {...matches} onPage={setPage} hideEmpty={notice?.unknownNickname} />
        </section>
      )}

      <Stats {...stats} />
    </main>
  );
}
