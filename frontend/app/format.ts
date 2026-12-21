// 캐릭터 이름은 저장 데이터에 없어 번호로 표시한다.
export const character = (num: number) => `#${num}`;

// 3/3 = 랭크/스쿼드(StatsController 기본값). 그 밖의 값은 번호 그대로 보여 준다.
export const mode = (matchingMode: number, teamMode: number) =>
  matchingMode === 3 && teamMode === 3 ? "랭크 스쿼드" : `모드 ${matchingMode} / 팀 ${teamMode}`;

export const percent = (ratio: number) => `${(ratio * 100).toFixed(1)}%`;
