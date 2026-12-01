package com.office.calendar.admin;

import com.office.calendar.member.MemberDto;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        log.info("DEFAULT CONDTRUCTOR");
        this.adminService = adminService;

    }

    // 관리자 목록 페이지
    @GetMapping("/list")
    public String list() {
        log.info("list()");

        return "admin/list";
    }

    // 관리자 목록 조회
    @GetMapping("/admins")
    @ResponseBody
    public Object admins(
            @RequestParam(required = false) String keyword
    ) {
        log.info("admins()");

        Map<String, Object> resultMap =
                adminService.admins(keyword);

        return resultMap;
    }

    // 사용자 목록 페이지
    @GetMapping("/userList")
    public String userList() {
        log.info("userList()");

        return "admin/userList";
    }

    // 사용자 목록 조회
    @GetMapping("/users")
    @ResponseBody
    public Object users() {
        log.info("users()");

        Map<String, Object> resultMap = adminService.users();

        return resultMap;

    }

    // 사용자 검색
    @GetMapping("/admin/member/search")
    public String searchMembers(@RequestParam String keyword,
                                Model model) {

        List<MemberDto> result =
                adminService.searchMembers(keyword);

        model.addAttribute("members", result);

        return "admin/member_list";
    }

    // 관리자 가입 신청 양식
    @GetMapping("/signup")
    public String signup() {
        // System.out.println("[MemberController] signup()");
        log.info("admin signup()");
        return "admin/signup_form";

    }

    // 관리자 가입 신청 확인
    @PostMapping("/signup_confirm")
    public String signupConfirm(MemberDto memberDto) {
        log.info("admin signupConfirm()");

        int result = adminService.signupConfirm(memberDto);

        if (result > 0) {
            return "redirect:/member/signin";
        }

        return "redirect:/admin/signup?error=true";

    }

    // 관리자 권한 변경
    @PutMapping("/{adminNo}/auth")
    public ResponseEntity<Map<String, Object>> updateAdminAuthority(
            @PathVariable int adminNo,
            @RequestBody Map<String, Integer> request
    ) {
        log.info("updateAdminAuthority()");

        if (request.get("authorityNo") == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("result", AdminService.UPDATE_ADMIN_AUTHORITY_FAIL));
        }

        Map<String, Object> resultMap =
                adminService.updateAdminAuthority(adminNo, request.get("authorityNo"));

        return ResponseEntity.ok(resultMap);
    }

    // 사용자 권한 변경
    @PutMapping("/users/{userNo}/auth")
    public ResponseEntity<Map<String, Object>> updateUserAuthority(
            @PathVariable int userNo,
            @RequestBody Map<String, Integer> request
    ) {
        log.info("updateUserAuthority()");

        if (request.get("authorityNo") == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("result", AdminService.UPDATE_USER_AUTHORITY_FAIL));
        }

        Map<String, Object> resultMap =
                adminService.updateUserAuthority(userNo, request.get("authorityNo"));

        return ResponseEntity.ok(resultMap);
    }

    @GetMapping("/file_check")
    public String fileCheck() {
        log.info("fileCheck()");

        return "admin/file_check";
    }

    @PostMapping("/file_check")
    @ResponseBody
    public Map<String, Object> fileCheck(
            @RequestParam String fileName
    ) {
        log.info("fileCheck() POST");

        return adminService.fileCheck(fileName);
    }

    @GetMapping("/upload_files")
    @ResponseBody
    public Map<String, Object> uploadFiles() {
        return adminService.uploadFiles();
    }

}
