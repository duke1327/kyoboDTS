package org.example.demo.dto;

// 회원이 어떤 경로로 가입했는지 구분한다
public enum AuthProvider {
    LOCAL,  // 화면의 사용자 등록 폼
    GOOGLE  // 구글 로그인
}
