package com.office.calendar.member;

import com.office.calendar.member.mapper.MemberMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import java.security.SecureRandom;
import java.util.Date;

@Slf4j
@Service
public class MemberService {

    public final static int USER_ID_ALREADY_EXIST = 0;
    public final static int USER_SIGNUP_SUCCESS = 1;
    public final static int USER_SIGNUP_FAIL = -1;

    public final static int MODIFY_SUCCESS = 1;
    public final static int MODIFY_FAIL = 0;

    public final static int NEW_PASSWORD_CREATION_SUCCESS = 1;
    public final static int NEW_PASSWORD_CREATION_FAIL = 0;

    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender javaMailSender;
    private final MemberMapper memberMapper;
    @Value("${spring.mail.username}")
    private String mailFrom;

    public MemberService(PasswordEncoder passwordEncoder,
                         JavaMailSender javaMailSender,
                         MemberMapper memberMapper) {
        this.passwordEncoder = passwordEncoder;
        this.javaMailSender = javaMailSender;
        this.memberMapper = memberMapper;
    }

    @Transactional
    public int signupConfirm(MemberDto memberDto) {
        log.info("signupConfirm()");

        boolean isMember = memberMapper.isMember(memberDto.getId());

        if (isMember) {
            return USER_ID_ALREADY_EXIST;
        }

        String encodedPW = passwordEncoder.encode(memberDto.getPw());
        memberDto.setPw(encodedPW);

        int result = memberMapper.insertMember(memberDto);

        return result > 0 ? USER_SIGNUP_SUCCESS : USER_SIGNUP_FAIL;
    }

    @Transactional
    public int adminSignupConfirm(MemberDto memberDto) {
        log.info("adminSignupConfirm()");

        boolean isMember = memberMapper.isMember(memberDto.getId());

        if (isMember) {
            return USER_ID_ALREADY_EXIST;
        }

        String encodedPW = passwordEncoder.encode(memberDto.getPw());
        memberDto.setPw(encodedPW);

        int result = memberMapper.insertAdminMember(memberDto);

        return result > 0 ? USER_SIGNUP_SUCCESS : USER_SIGNUP_FAIL;
    }

    public String signinConfirm(MemberDto memberDto) {
        log.info("signinConfirm()");

        MemberDto selectedMemberDto = memberMapper.selectMemberByID(memberDto.getId());

        if (selectedMemberDto != null &&
                passwordEncoder.matches(memberDto.getPw(), selectedMemberDto.getPw())) {
            log.info("MEMBER LOGIN SUCCESS!!");
            return selectedMemberDto.getId();
        }

        log.info("MEMBER LOGIN FAIL!!");
        return null;
    }

    public MemberDto modify(String loginedID) {
        log.info("modify()");

        return memberMapper.selectMemberByID(loginedID);
    }

    @Transactional
    public int modifyConfirm(MemberDto memberDto) {
        log.info("modifyConfirm()");

        String encodedPW = passwordEncoder.encode(memberDto.getPw());
        memberDto.setPw(encodedPW);

        int result = memberMapper.updateMember(memberDto);

        return result > 0 ? MODIFY_SUCCESS : MODIFY_FAIL;
    }

    @Transactional
    public int findpasswordConfirm(MemberDto memberDto) {
        log.info("findpasswordConfirm()");

        MemberDto selectedMemberDto = memberMapper.selectMemberByIDAndMail(memberDto);

        if (selectedMemberDto == null) {
            return NEW_PASSWORD_CREATION_FAIL;
        }

        String newPassword = createNewPassword();
        memberDto.setPw(passwordEncoder.encode(newPassword));

        int result = memberMapper.updatePassword(memberDto);

        if (result > 0) {
            sendNewPasswordByMail(memberDto.getMail(), newPassword);
            return NEW_PASSWORD_CREATION_SUCCESS;
        }

        return NEW_PASSWORD_CREATION_FAIL;
    }

    private String createNewPassword() {
        log.info("createNewPassword()");

        char[] chars = new char[] {
                '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
                'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j',
                'k', 'l', 'm', 'n', 'o', 'p', 'q', 'r', 's', 't',
                'u', 'v', 'w', 'x', 'y', 'z'
        };

        StringBuilder stringBuilder = new StringBuilder();
        SecureRandom secureRandom = new SecureRandom();
        secureRandom.setSeed(new Date().getTime());

        for (int i = 0; i < 8; i++) {
            int index = secureRandom.nextInt(chars.length);

            if (index % 2 == 0) {
                stringBuilder.append(String.valueOf(chars[index]).toUpperCase());
            } else {
                stringBuilder.append(String.valueOf(chars[index]).toLowerCase());
            }
        }

        log.info("NEW PASSWORD: {}", stringBuilder.toString());

        return stringBuilder.toString();
    }

    private void sendNewPasswordByMail(String toMailAddr, String newPassword) {
        log.info("sendNewPasswordByMail()");

        SimpleMailMessage simpleMailMessage = new SimpleMailMessage();
        simpleMailMessage.setTo(toMailAddr);
        simpleMailMessage.setSubject("[MyCalendar] 새 비밀번호 안내입니다.");
        simpleMailMessage.setText("새 비밀번호: " + newPassword);
        simpleMailMessage.setFrom(mailFrom);

        javaMailSender.send(simpleMailMessage);
    }
}