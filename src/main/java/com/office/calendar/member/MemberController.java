package com.office.calendar.member;

import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;

@Slf4j
@Controller
@RequestMapping("/member")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;

    }

    // 회원 가입 양식
    @GetMapping("/signup")
    public String signup() {
        // System.out.println("[MemberController] signup()");
        log.info("signup()");
        return "member/signup_form";

    }

    // 회원 가입 확인
    @PostMapping("/signup_confirm")
    public String signupConfirm(MemberDto memberDto, Model model) {
        // System.out.println("[MemberController] signupConfirm()");
        log.info("signupConfirm()");

        int result = memberService.signupConfirm(memberDto);
        if (result > 0) {
            return "redirect:/member/signin";
        }

        return "redirect:/member/signup";

    }
    
    // 로그인 양식
    @GetMapping("/signin")
    public String signin() {
        // System.out.println("[MemberController] signin()");
        log.info("signin()");
        return "member/signin_form";

    }

    // 로그인 확인

    @PostMapping("/signin_confirm")
    public String signinConfirm(MemberDto memberDto,
                                Model model,
                                HttpSession session) {
        // System.out.println("[MemberController] signinConfirm()");
        log.info("signinConfirm()");

        String loginedID = memberService.signinConfirm(memberDto);

        if (loginedID != null) {
            session.setAttribute("loginedID", loginedID);
            session.setMaxInactiveInterval(60 * 30);

            return "redirect:/";   // 로그인 성공 → 홈
        }

        return "redirect:/member/signin?error=true";   // 실패 → 다시 로그인

    }


    // 로그 아웃 확인
    /*
    @GetMapping("/signout_confirm")
    public String signoutConfirm(HttpSession session) {
        // System.out.println("[MemberController] signoutConfirm()");
        log.info("signoutConfirm()");

        String nextPage = "redirect:/";

        session.invalidate();

        return nextPage;

    }
    */

    // 계정 정보 수정 양식
    @GetMapping("/modify")
    public String modify(HttpSession session, Model model, Principal principal) {
        // System.out.println("[MemberController] modify()");
        log.info("modify()");

        String nextPage = "member/modify_form";

        /*
        Object obj = session.getAttribute("loginedID");
        if (obj == null)
            return "redirect:/member/signin";
        */

        // String loginedID = String.valueOf(session.getAttribute("loginedID"));
        // MemberDto loginedMemberDto = memberService.modify(loginedID);
        MemberDto loginedMemberDto = memberService.modify(principal.getName());
        model.addAttribute("loginedMemberDto", loginedMemberDto);

        return nextPage;

    }

    // 계정 정보 수정 확인
    @PostMapping("/modify_confirm")
    public String modifyConfirm(MemberDto memberDto, Model model) {
        // System.out.println("[MemberController] modifyConfirm()");
        log.info("modifyConfirm()");

        int result = memberService.modifyConfirm(memberDto);
        if (result > 0) {
            return "redirect:/";
        }

        return "redirect:/member/modify";

    }

    // 비밀번호 찾기 양식
    @GetMapping("/findpassword")
    public String findpassword() {
        // System.out.println("[MemberController] findpassword()");
        log.info("findpassword()");

        String nextPage = "member/findpassword_form";

        return nextPage;

    }

    // 비밀번호 찾기 확인
    @PostMapping("/findpassword_confirm")
    public String findpasswordConfirm(MemberDto memberDto, Model model) {
        // System.out.println("[MemberController] findpasswordConfirm()");
        log.info("findpasswordConfirm()");

        int result = memberService.findpasswordConfirm(memberDto);
        if (result > 0) {
            return "redirect:/member/signin";
        }
        return "redirect:/member/findpassword";

    }

    // 로그인 결과
    /*@GetMapping("/signin_result")
    public String signinResult(@RequestParam(value = "loginedID", required = false) String loginedID,
                               Model model) {
        log.info("signinResult()");

        String nextPage = "member/signin_result";
        model.addAttribute("loginedID", loginedID);

        return nextPage;

    }*/

    // 권한이 없는 경우
    @GetMapping("/access_denied")
    public String accessDenied() {
        log.info("accessDenied()");

        String nextPage = "member/access_denied";

        return nextPage;

    }

}
