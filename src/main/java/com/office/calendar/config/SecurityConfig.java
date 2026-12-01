package com.office.calendar.config;

import com.office.calendar.member.security.MemberAccessDeniedHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Slf4j
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
                .cors(cors -> cors.disable())
                .csrf(csrf -> csrf.disable());

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/",
                                "/css/**",
                                "/img/**",
                                "/js/**",
                                "/member/signup",
                                "/member/signup_confirm",
                                "/member/signin",
                                "/member/findpassword",
                                "/member/findpassword_confirm",
                                "/admin/signup",
                                "/admin/signup_confirm"
                        ).permitAll()

                        .requestMatchers("/planner/**")
                        .hasAnyRole("USER", "ADMIN", "SUPER_ADMIN")

                        /*
                         * [취약점 시연용]
                         * 관리자 페이지 접근을 권한이 아닌 로그인 여부만으로 허용
                         * → 로그인 응답값 변조 후 프론트에서 /admin/list로 이동 가능
                         */
                        .requestMatchers("/admin/**")
                        .authenticated()

                        /*
                         * [주의]
                         * 아래처럼 권한 변경 API도 authenticated()로 두면
                         * 일반 사용자도 요청만 만들면 권한 변경이 가능해지는 취약 구조가 됨.
                         * 시연용으로만 사용.
                         */
                        .requestMatchers(HttpMethod.PUT, "/admin/users/*/auth")
                        .authenticated()

                        .anyRequest().authenticated()
                );

        http
                .formLogin(login -> login
                        .loginPage("/member/signin")
                        .loginProcessingUrl("/member/signin_confirm")
                        .usernameParameter("id")
                        .passwordParameter("pw")
                        .successHandler((request, response, authentication) -> {

                            log.info("signin successHandler()");

                            String id = authentication.getName();

                            String role = authentication.getAuthorities().stream()
                                    .findFirst()
                                    .map(GrantedAuthority::getAuthority)
                                    .orElse("ROLE_USER");

                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("""
                                    {
                                      "result": "success",
                                      "id": "%s",
                                      "role": "%s"
                                    }
                                    """.formatted(id, role));
                        })
                        .failureHandler((request, response, exception) -> {
                            log.info("signin failureHandler()");

                            response.setStatus(401);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("""
                                    {
                                      "result": "fail",
                                      "message": "아이디 또는 비밀번호가 올바르지 않습니다."
                                    }
                                    """);
                        })
                        .permitAll()
                );

        http
                .logout(logout -> logout
                        .logoutUrl("/member/signout_confirm")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            log.info("signout logoutSuccessHandler()");
                            response.sendRedirect("/");
                        })
                );

        http
                .exceptionHandling(exception -> exception
                        .accessDeniedHandler(new MemberAccessDeniedHandler()));

        return http.build();
    }
}