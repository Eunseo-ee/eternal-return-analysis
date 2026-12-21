import { DependencyList, useEffect, useState } from "react";

export type Load<T> = { loading: boolean; data?: T; error?: unknown };

/** load 가 null 이면 아무것도 읽지 않는다. 의존값이 바뀌면 이전 요청은 버린다. */
export function useLoad<T>(load: ((signal: AbortSignal) => Promise<T>) | null, deps: DependencyList): Load<T> {
  const [state, setState] = useState<Load<T>>({ loading: true });

  useEffect(() => {
    if (!load) return;
    const controller = new AbortController();
    setState({ loading: true });
    load(controller.signal).then(
      (data) => controller.signal.aborted || setState({ loading: false, data }),
      (error) => controller.signal.aborted || setState({ loading: false, error }),
    );
    return () => controller.abort();
    // load 는 렌더마다 새로 만들어지므로 deps 로만 다시 실행한다.
  }, deps);

  return state;
}
