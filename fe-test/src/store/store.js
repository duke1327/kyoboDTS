import { configureStore } from '@reduxjs/toolkit'
import userReducer from './userSlice'
import authReducer, { sessionExpired } from './authSlice'
import { setSessionExpiredHandler } from '../api/apiClient'

export const store = configureStore({
  reducer: {
    user: userReducer,
    auth: authReducer,
  },
})

// 토큰 갱신이 최종 실패하면 로그인 화면으로 (ProtectedRoute 가 /login 으로 보낸다)
setSessionExpiredHandler(() => store.dispatch(sessionExpired()))
