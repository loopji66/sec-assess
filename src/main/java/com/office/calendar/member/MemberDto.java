package com.office.calendar.member;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private int no;

    private String id;
    private String pw;
    private String mail;
    private String phone;

    // 권한 번호
    private int authority_no;

    // JOIN 조회용
    private String role_name;

    private LocalDateTime reg_date;
    private LocalDateTime mod_date;

}