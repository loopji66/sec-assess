package com.office.calendar.member.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

/*
Spring Security에서 AccessDeniedHandler 인터페이스를 구현한 클래스는
접근 거부(Access Denied) 시 실행되는 핸들러 기능을 가지게 됩니다.
즉 인가(Authorication) 실패 시의 동작하게 됩니다.
 */
@Slf4j
public class MemberAccessDeniedHandler implements AccessDeniedHandler {

    // handle()은 접근 거부 시 실행되는 메서드입니다.
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
        log.info("handle()");

        // 사용자가 접근 권한이 없는 페이지에 접근하면
        // ‘/member/access_denied’ 페이지로 리다이렉트하도록 지정합니다.
        response.sendRedirect("/member/access_denied");

    }
}
