import { createAsyncThunk, createSlice } from "@reduxjs/toolkit";
import apiClient, { clearAccessToken, refreshAccessToken } from "../api/apiClient";

// 앱 시작 시: 리프레시 쿠키로 액세스 토큰을 받고 → 내 정보를 불러온다
// 구글 로그인 직후(?social=ok)와 새로고침 모두 이 한 곳에서 처리한다
export const initAuth = createAsyncThunk(
    "auth/init",
    async (_, { rejectWithValue }) => {
        try {
            await refreshAccessToken();
            const res = await apiClient.get("/api/me");
            return res.data;
        } catch {
            return rejectWithValue(null); // 쿠키 없음/만료 = 로그인 안 된 상태 (오류 아님)
        }
    },
    {
        // StrictMode 에서 두 번 dispatch 돼도 처음 한 번만 실행
        condition: (_, { getState }) => getState().auth.status === "idle",
    },
);

export const logout = createAsyncThunk("auth/logout", async () => {
    try {
        await apiClient.post("/api/auth/logout"); // 서버의 리프레시 토큰 폐기 + 쿠키 삭제
    } finally {
        clearAccessToken();
    }
});

const authSlice = createSlice({
    name: "auth",
    initialState: {
        // idle: 아직 확인 전 / loading: 확인 중 / authenticated / anonymous
        status: "idle",
        user: null, // { id, name, email, roles }
    },
    reducers: {
        // 토큰 갱신이 최종 실패 (리프레시 만료·재사용 감지 등) → 다시 로그인
        sessionExpired(state) {
            state.status = "anonymous";
            state.user = null;
        },
    },
    extraReducers: (builder) => {
        builder
            .addCase(initAuth.pending, (state) => {
                state.status = "loading";
            })
            .addCase(initAuth.fulfilled, (state, action) => {
                state.status = "authenticated";
                state.user = action.payload;
            })
            .addCase(initAuth.rejected, (state) => {
                state.status = "anonymous";
                state.user = null;
            })
            .addCase(logout.fulfilled, (state) => {
                state.status = "anonymous";
                state.user = null;
            })
            .addCase(logout.rejected, (state) => {
                // 서버 호출이 실패해도 화면에서는 로그아웃시킨다
                state.status = "anonymous";
                state.user = null;
            });
    },
});

export const { sessionExpired } = authSlice.actions;
export default authSlice.reducer;
