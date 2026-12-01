/*
package com.office.calendar.admin;

import com.office.calendar.member.MemberDto;
import com.office.calendar.member.jpa.AuthorityEntity;
import com.office.calendar.member.jpa.MemberEntity;
import com.office.calendar.member.jpa.MemberRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AdminService {

    public final static int UPDATE_ADMIN_AUTHORITY_SUCCESS  = 1;
    public final static int UPDATE_ADMIN_AUTHORITY_FAIL     = 0;

    private final MemberRepository memberRepository;

    public AdminService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;

    }

    public Map<String, Object> admins() {
        log.info("admins()");

        Map<String, Object> resultMap = new HashMap<>();

        List<MemberEntity> memberEntities = memberRepository.findAll();
        log.info("memberEntities: {}", memberEntities);

        List<MemberDto> admins = memberEntities.stream()
                .map(MemberEntity::toDto)
                .collect(Collectors.toUnmodifiableList());Collectors.toList();

        resultMap.put("admins", admins);

        return resultMap;

    }

    @Transactional
    public Map<String, Object> updateAdminAuthority(int adminNo, Integer authorityNo) {
        log.info("updateAdminAuthority()");

        Map<String, Object> resultMap = new HashMap<>();

        Optional<MemberEntity> optionalMember =
                memberRepository.findById(adminNo);
        if (optionalMember.isPresent()) {
            MemberEntity memberEntity = optionalMember.get();

            Byte targetAuthorityNo = 1;
           */
/*
            if (authorityNo == 2)
                targetAuthorityNo = 2;
            else if (authorityNo == 3)
                targetAuthorityNo = 3;
*//*

            memberEntity.setAuthorityEntity(AuthorityEntity.builder()
                            .authNo(targetAuthorityNo)
                            .build());
            // flush: 변견 사항 즉시 DB 반영
            memberRepository.saveAndFlush(memberEntity);
            resultMap.put("result", UPDATE_ADMIN_AUTHORITY_SUCCESS);
            resultMap.put("mod_date", memberEntity.toDto().getMod_date());

        } else {
            resultMap.put("result", UPDATE_ADMIN_AUTHORITY_FAIL);

        }

        return resultMap;

    }

    public int signupConfirm(MemberDto memberDto) {
    }

    public String signinConfirm(MemberDto memberDto) {
    }
}
*/


package com.office.calendar.admin;

import com.office.calendar.member.MemberDto;
import com.office.calendar.member.MemberService;
import com.office.calendar.member.mapper.MemberMapper;
import com.office.calendar.planner.PlannerDto;
import com.office.calendar.planner.mapper.PlannerMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AdminService {

    public final static int UPDATE_ADMIN_AUTHORITY_SUCCESS = 1;
    public final static int UPDATE_ADMIN_AUTHORITY_FAIL = 0;
    public final static int UPDATE_USER_AUTHORITY_SUCCESS = 1;
    public final static int UPDATE_USER_AUTHORITY_FAIL = 0;

    private final MemberMapper memberMapper;
    private final MemberService memberService;
    private final PlannerMapper plannerMapper;

    public AdminService(MemberMapper memberMapper,
                        MemberService memberService,
                        PlannerMapper plannerMapper) {
        this.memberMapper = memberMapper;
        this.memberService = memberService;
        this.plannerMapper = plannerMapper;
    }

    public Map<String, Object> admins(String keyword) {
        log.info("admins()");

        Map<String, Object> resultMap = new HashMap<>();

        List<MemberDto> admins =
                memberMapper.selectAdmins(keyword);

        resultMap.put("admins", admins);

        return resultMap;
    }
    @Transactional
    public Map<String, Object> updateAdminAuthority(int adminNo, Integer authorityNo) {
        log.info("updateAdminAuthority()");

        Map<String, Object> resultMap = new HashMap<>();

        // SUPER_ADMIN으로 변경 금지
        if (authorityNo == 1) {
            resultMap.put("result", UPDATE_ADMIN_AUTHORITY_FAIL);
            resultMap.put("message", "SUPER_ADMIN 권한으로는 변경할 수 없습니다.");
            return resultMap;
        }

        MemberDto memberDto = new MemberDto();
        memberDto.setNo(adminNo);
        memberDto.setAuthority_no(authorityNo);

        int result = memberMapper.updateMemberAuthority(memberDto);

        if (result > 0) {
            resultMap.put("result", UPDATE_ADMIN_AUTHORITY_SUCCESS);
        } else {
            resultMap.put("result", UPDATE_ADMIN_AUTHORITY_FAIL);
        }

        return resultMap;
    }

    @Transactional
    public Map<String, Object> updateUserAuthority(int userNo, Integer authorityNo) {
        log.info("updateUserAuthority()");

        Map<String, Object> resultMap = new HashMap<>();

        // 사용자 권한은 PRE_USER(5), USER(4)만 허용
        if (authorityNo != 4 && authorityNo != 5) {
            resultMap.put("result", UPDATE_USER_AUTHORITY_FAIL);
            resultMap.put("message", "사용자 권한만 변경할 수 있습니다.");
            return resultMap;
        }

        MemberDto memberDto = new MemberDto();
        memberDto.setNo(userNo);
        memberDto.setAuthority_no(authorityNo);

        int result = memberMapper.updateMemberAuthority(memberDto);

        if (result > 0) {
            resultMap.put("result", UPDATE_USER_AUTHORITY_SUCCESS);
        } else {
            resultMap.put("result", UPDATE_USER_AUTHORITY_FAIL);
        }

        return resultMap;
    }

    @Transactional
    public int signupConfirm(MemberDto memberDto) {
        log.info("admin signupConfirm()");

        return memberService.adminSignupConfirm(memberDto);
    }

    public Map<String, Object> users() {
        log.info("users()");

        Map<String, Object> resultMap = new HashMap<>();

        List<MemberDto> users = memberMapper.selectUserMembers();

        resultMap.put("users", users);

        return resultMap;
    }

    public Map<String, Object> fileCheck(String fileName) {

        Map<String, Object> resultMap = new HashMap<>();

        try {

            String cmd =
                    "cmd /c dir C:\\planUploadImg\\" + fileName;

            Process process =
                    Runtime.getRuntime().exec(cmd);

            BufferedReader br =
                    new BufferedReader(
                            new InputStreamReader(
                                    process.getInputStream()
                            )
                    );

            String result =
                    br.lines().collect(Collectors.joining("\n"));

            resultMap.put("result", result);

        } catch (Exception e) {

            resultMap.put("result", "ERROR");

        }

        return resultMap;

    }

    public Map<String, Object> uploadFiles() {
        Map<String, Object> resultMap = new HashMap<>();
        List<PlannerDto> files = plannerMapper.selectUploadFiles();
        resultMap.put("files", files);
        return resultMap;
    }

    public List<MemberDto> searchMembers(String keyword) {
        return memberMapper.searchMembers(keyword);
    }
}
