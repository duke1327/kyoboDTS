import axios from "axios";

// 백엔드 주소. .env 의 VITE_API_URL 로 바꿀 수 있다
export const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

// ── 액세스 토큰: 메모리에만 둔다 ──────────────────────────────
// localStorage 에 두면 XSS 로 훔쳐 갈 수 있다. 새로고침하면 사라지지만,
// 앱이 시작될 때 리프레시 쿠키(HttpOnly)로 다시 받아 온다 (authSlice.initAuth)
let accessToken = null;

export function setAccessToken(token) {
    accessToken = token;
}

export function clearAccessToken() {
    accessToken = null;
}

// 토큰 갱신이 최종 실패했을 때(다시 로그인 필요) 알릴 곳. store.js 에서 등록한다
// (여기서 store 를 import 하면 순환 참조가 생긴다)
let onSessionExpired = () => {};

export function setSessionExpiredHandler(handler) {
    onSessionExpired = handler;
}

// ── 공용 axios ────────────────────────────────────────────
const apiClient = axios.create({
    baseURL: API_URL,
    withCredentials: true, // 리프레시 쿠키를 주고받는다 (/api/auth 경로에만 실림)
});

apiClient.interceptors.request.use((config) => {
    if (accessToken) {
        config.headers.Authorization = `Bearer ${accessToken}`;
    }
    return config;
});

// ── 토큰 갱신: 동시에 몇 번 불려도 실제 요청은 한 번 ─────────────
// 리프레시 토큰은 쓸 때마다 바뀐다(회전). 같은 토큰으로 두 번 갱신하면
// 서버가 "재사용(탈취)"으로 보고 모든 기기를 로그아웃시킨다.
// 그래서 진행 중인 갱신이 있으면 그 결과를 같이 기다린다
// (StrictMode 의 effect 두 번 실행, 401 여러 개 동시 발생 모두 여기서 막는다)
let refreshing = null;

export function refreshAccessToken() {
    if (!refreshing) {
        refreshing = axios
            .post(`${API_URL}/api/auth/refresh`, null, { withCredentials: true })
            .then((res) => {
                setAccessToken(res.data.accessToken);
                return res.data.accessToken;
            })
            .catch((error) => {
                clearAccessToken();
                throw error;
            })
            .finally(() => {
                refreshing = null;
            });
    }
    return refreshing;
}

// 401 이면 한 번만 갱신하고 원래 요청을 다시 보낸다
apiClient.interceptors.response.use(
    (res) => res,
    async (error) => {
        const original = error.config;
        const isAuthCall = original?.url?.startsWith("/api/auth/");

        if (error.response?.status === 401 && original && !original._retried && !isAuthCall) {
            original._retried = true;
            try {
                const token = await refreshAccessToken();
                original.headers.Authorization = `Bearer ${token}`;
                return apiClient(original);
            } catch {
                onSessionExpired();
            }
        }
        return Promise.reject(error);
    },
);

export default apiClient;
