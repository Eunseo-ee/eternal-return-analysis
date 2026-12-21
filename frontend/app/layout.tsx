import type { ReactNode } from "react";
import "./globals.css";

export const metadata = { title: "이터널 리턴 전적 분석" };

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="ko">
      <body>{children}</body>
    </html>
  );
}
