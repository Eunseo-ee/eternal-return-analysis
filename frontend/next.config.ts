import type { NextConfig } from "next";

// 백엔드 주소. 비밀값이 아니다(API 키는 백엔드에만 있다).
const backend = process.env.BACKEND_URL ?? "http://127.0.0.1:8080";

const nextConfig: NextConfig = {
  // 브라우저는 같은 출처(/api/*)만 호출하고 Next 서버가 백엔드로 넘긴다. CORS 설정이 필요 없다.
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${backend}/api/:path*` }];
  },
  // 수집 API 는 동기 호출이다. 외부 API 호출마다 최대 10초(백엔드 read-timeout)라 프록시 기본값 30초보다 길어질 수 있다.
  experimental: { proxyTimeout: 60_000 },
};

export default nextConfig;
