package com.office.calendar.member.security;

import com.office.calendar.member.MemberDto;
import com.office.calendar.member.mapper.MemberMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class MemberDetailsService implements UserDetailsService {

    private final MemberMapper memberMapper;

    public MemberDetailsService(MemberMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String id)
            throws UsernameNotFoundException {

        log.info("loadUserByUsername()");

        MemberDto memberDto = memberMapper.selectMemberByID(id);

        if (memberDto == null) {
            throw new UsernameNotFoundException("사용자를 찾을 수 없습니다.");
        }

        log.info("memberDto: {}", memberDto);

        return User.builder()
                .username(memberDto.getId())
                .password(memberDto.getPw())
                .authorities(
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + memberDto.getRole_name()
                                )
                        )
                )
                .build();

    }

}