import { useEffect } from "react";
import { useDispatch, useSelector } from "react-redux";
import { Navigate, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import UserForm from "./components/UserForm";
import UserList from "./components/UserList";
import LoginPage from "./components/LoginPage";
import ProtectedRoute from "./components/ProtectedRoute";
import { initAuth, logout } from "./store/authSlice";

import "./App.css";

function App() {
    const dispatch = useDispatch();
    const navigate = useNavigate();
    const location = useLocation();
    const { status, user } = useSelector((state) => state.auth);

    // 앱 시작 시 한 번: 리프레시 쿠키가 있으면 로그인 상태로 복원
    // (구글 로그인 직후 /?social=ok 로 돌아온 경우와 새로고침 모두 여기서 처리)
    useEffect(() => {
        dispatch(initAuth());
    }, [dispatch]);

    // 구글 로그인에서 돌아온 표시(?social=ok)는 주소창에서 지운다
    useEffect(() => {
        if (status !== "idle" && status !== "loading" && location.search.includes("social=")) {
            navigate(location.pathname, { replace: true });
        }
    }, [status, location, navigate]);

    const handleLogout = async () => {
        await dispatch(logout());
        navigate("/login", { replace: true });
    };

    return (
        <main className="app-shell">
            <header className="app-header">
                <div className="app-header-top">
                    <p className="app-eyebrow">USER MANAGEMENT</p>
                    {status === "authenticated" && (
                        <div className="auth-bar">
                            <span className="auth-user">
                                <strong>{user?.name}</strong>
                                <span>{user?.email}</span>
                            </span>
                            <button type="button" className="logout-button" onClick={handleLogout}>
                                로그아웃
                            </button>
                        </div>
                    )}
                </div>
                <h1>사용자 관리</h1>
                <p className="app-description">
                    사용자를 등록하고 목록을 확인할 수 있습니다.
                </p>
            </header>
            <Routes>
                <Route
                    path="/login"
                    element={status === "authenticated" ? <Navigate to="/" replace /> : <LoginPage />}
                />
                <Route
                    path="/"
                    element={
                        <ProtectedRoute>
                            <section className="user-form-card">
                                <UserForm />
                            </section>
                            <section className="user-list-card">
                                <UserList />
                            </section>
                        </ProtectedRoute>
                    }
                />
                <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
        </main>
    );
}

export default App;
