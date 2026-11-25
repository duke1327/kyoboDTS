import { useSearchParams } from "react-router-dom";
import { FcGoogle } from "react-icons/fc";
import { API_URL } from "../api/apiClient";

// 백엔드 GoogleLoginFailureHandler 가 /login?error=<이유> 로 돌려보낸다
const ERROR_MESSAGES = {
    access_denied: "구글 로그인을 취소했습니다.",
    link_failed: "기존 회원과 연결할 수 없습니다. 이메일 인증이 된 구글 계정인지 확인하세요.",
    invalid_client: "구글 클라이언트 설정이 올바르지 않습니다. (client-id / secret 확인)",
    authorization_request_not_found: "로그인 요청이 만료되었습니다. 다시 시도하세요.",
};

function LoginPage() {
    const [params] = useSearchParams();
    const error = params.get("error");

    // fetch/axios 가 아니라 페이지 이동이다: 구글 로그인 화면을 거쳐 백엔드가 다시 이 앱으로 보낸다
    const loginWithGoogle = () => {
        window.location.href = `${API_URL}/oauth2/authorization/google`;
    };

    return (
        <section className="user-form-card login-card">
            <div className="section-heading">
                <h2>로그인</h2>
                <p>구글 계정으로 로그인하면 사용자 관리 화면을 이용할 수 있습니다.</p>
            </div>

            {error && (
                <p className="form-error" role="alert">
                    {ERROR_MESSAGES[error] ?? `로그인에 실패했습니다. (${error})`}
                </p>
            )}

            <button type="button" className="google-button" onClick={loginWithGoogle}>
                <FcGoogle aria-hidden="true" size={20} />
                Google 계정으로 로그인
            </button>
        </section>
    );
}

export default LoginPage;
