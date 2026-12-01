package com.office.calendar.member;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Repository
public class MemberDao {

    private final JdbcTemplate jdbcTemplate;

    public MemberDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<MemberDto> memberRowMapper = (rs, rowNum) -> {
        MemberDto memberDto = new MemberDto();

        memberDto.setNo(rs.getInt("NO"));
        memberDto.setId(rs.getString("ID"));
        memberDto.setPw(rs.getString("PW"));
        memberDto.setMail(rs.getString("MAIL"));
        memberDto.setPhone(rs.getString("PHONE"));
        memberDto.setAuthority_no(rs.getInt("AUTHORITY_NO"));

        try {
            memberDto.setRole_name(rs.getString("ROLE_NAME"));
        } catch (Exception ignored) {}

        Timestamp regDate = rs.getTimestamp("REG_DATE");
        Timestamp modDate = rs.getTimestamp("MOD_DATE");

        memberDto.setReg_date(regDate != null ? regDate.toLocalDateTime() : null);
        memberDto.setMod_date(modDate != null ? modDate.toLocalDateTime() : null);

        return memberDto;
    };

    public boolean isMember(String id) {
        String sql = "SELECT COUNT(*) FROM MEMBER WHERE ID = ?";

        Integer result = jdbcTemplate.queryForObject(sql, Integer.class, id);
        return result != null && result > 0;
    }

    public int insertMember(MemberDto memberDto) {
        String sql = """
                INSERT INTO MEMBER(ID, PW, MAIL, PHONE, AUTHORITY_NO, REG_DATE)
                VALUES(?, ?, ?, ?, 5, NOW())
                """;

        return jdbcTemplate.update(
                sql,
                memberDto.getId(),
                memberDto.getPw(),
                memberDto.getMail(),
                memberDto.getPhone()
        );
    }

    public int insertAdminMember(MemberDto memberDto) {
        String sql = """
                INSERT INTO MEMBER(ID, PW, MAIL, PHONE, AUTHORITY_NO, REG_DATE)
                VALUES(?, ?, ?, ?, 3, NOW())
                """;

        return jdbcTemplate.update(
                sql,
                memberDto.getId(),
                memberDto.getPw(),
                memberDto.getMail(),
                memberDto.getPhone()
        );
    }

    public MemberDto selectMemberByID(String id) {
        String sql = """
                SELECT
                    M.NO,
                    M.ID,
                    M.PW,
                    M.MAIL,
                    M.PHONE,
                    M.AUTHORITY_NO,
                    A.ROLE_NAME,
                    M.REG_DATE,
                    M.MOD_DATE
                FROM MEMBER M
                JOIN AUTHORITY A
                ON M.AUTHORITY_NO = A.NO
                WHERE M.ID = ?
                """;

        List<MemberDto> memberDtos = new ArrayList<>();

        try {
            memberDtos = jdbcTemplate.query(sql, memberRowMapper, id);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return memberDtos.size() > 0 ? memberDtos.get(0) : null;
    }

    public int updateMember(MemberDto memberDto) {
        String sql = """
                UPDATE MEMBER
                SET
                    PW = ?,
                    MAIL = ?,
                    PHONE = ?,
                    MOD_DATE = NOW()
                WHERE NO = ?
                """;

        return jdbcTemplate.update(
                sql,
                memberDto.getPw(),
                memberDto.getMail(),
                memberDto.getPhone(),
                memberDto.getNo()
        );
    }

    public MemberDto selectMemberByIDAndMail(MemberDto memberDto) {
        String sql = """
                SELECT
                    M.NO,
                    M.ID,
                    M.PW,
                    M.MAIL,
                    M.PHONE,
                    M.AUTHORITY_NO,
                    A.ROLE_NAME,
                    M.REG_DATE,
                    M.MOD_DATE
                FROM MEMBER M
                JOIN AUTHORITY A
                ON M.AUTHORITY_NO = A.NO
                WHERE M.ID = ?
                AND M.MAIL = ?
                """;

        List<MemberDto> memberDtos = new ArrayList<>();

        try {
            memberDtos = jdbcTemplate.query(
                    sql,
                    memberRowMapper,
                    memberDto.getId(),
                    memberDto.getMail()
            );
        } catch (Exception e) {
            e.printStackTrace();
        }

        return memberDtos.size() > 0 ? memberDtos.get(0) : null;
    }

    public int updatePassword(String id, String encodedNewPW) {
        String sql = """
                UPDATE MEMBER
                SET
                    PW = ?,
                    MOD_DATE = NOW()
                WHERE ID = ?
                """;

        return jdbcTemplate.update(sql, encodedNewPW, id);
    }
}