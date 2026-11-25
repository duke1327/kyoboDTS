import { useSelector } from "react-redux";
import { Navigate } from "react-router-dom";

// 로그인한 사용자만 children 을 본다. 확인 중에는 잠깐 대기 문구
function ProtectedRoute({ children }) {
    const status = useSelector((state) => state.auth.status);

    if (status === "idle" || status === "loading") {
        return <p className="auth-loading">로그인 상태를 확인하는 중…</p>;
    }
    if (status !== "authenticated") {
        return <Navigate to="/login" replace />;
    }
    return children;
}

export default ProtectedRoute;
