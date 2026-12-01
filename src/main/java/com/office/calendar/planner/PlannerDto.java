package com.office.calendar.planner;

import com.office.calendar.planner.jpa.PlannerEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlannerDto {

    private int no;                 // 일정 NO(PK)
    private int ori_no;             // 일정 원본 NO
    private String owner_id;        // 일정 소유자 ID
    private String ori_owner_id;    // 일정 원본 소유자 ID
    private int year;               // 일정 연도
    private int month;              // 일정 원
    private int date;               // 일정 일
    private String title;           // 일정 제목
    private String body;            // 일정 내용
    private String img_name;        // 첨부 파일(이미지)명
    private String reg_date;        // 등록일
    private String mod_date;        // 수정일

    public PlannerEntity toEntity() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return PlannerEntity.builder()
                .planNo(no)
                .planOriNo(ori_no)
                .planOwnerId(owner_id)
                .planOriOwnerId(ori_owner_id)
                .planYear(year)
                .planMonth(month)
                .planDate(date)
                .planTitle(title)
                .planBody(body)
                .planImgName(img_name)
                .planRegDate(reg_date != null ? LocalDateTime.parse(reg_date, formatter) : null)
                .planModDate(mod_date != null ? LocalDateTime.parse(mod_date, formatter) : null)
                .build();

    }

}
