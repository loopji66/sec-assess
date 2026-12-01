package com.office.calendar.planner;

import com.office.calendar.planner.mapper.PlannerMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class PlannerService {

    public static final int PLAN_WRITE_FAIL = 0;
    public static final int PLAN_WRITE_SUCCESS = 1;

    public static final int PLAN_MODIFY_FAIL = 0;
    public static final int PLAN_MODIFY_SUCCESS = 1;

    public static final int PLAN_DELETE_FAIL = 0;
    public static final int PLAN_DELETE_SUCCESS = 1;

    private final PlannerMapper plannerMapper;

    public PlannerService(PlannerMapper plannerMapper) {
        this.plannerMapper = plannerMapper;
    }

    // 일정 등록
    @Transactional
    public Map<String, Object> writePlan(PlannerDto plannerDto) {
        log.info("writePlan()");

        Map<String, Object> resultMap = new HashMap<>();

        plannerDto.setOri_owner_id(plannerDto.getOwner_id());

        int insertResult = plannerMapper.insertPlan(plannerDto);

        if (insertResult > 0) {
            plannerDto.setOri_no(plannerDto.getNo());
            plannerMapper.updatePlanOriNo(plannerDto);

            resultMap.put("result", PLAN_WRITE_SUCCESS);
        } else {
            resultMap.put("result", PLAN_WRITE_FAIL);
        }

        return resultMap;
    }

    // 월별 일정 조회
    public Map<String, Object> getPlans(Map<String, Object> reqData) {
        log.info("getPlans()");

        Map<String, Object> resultMap = new HashMap<>();

        List<PlannerDto> plans =
                plannerMapper.selectPlansByMonth(reqData);

        resultMap.put("plans", plans);

        return resultMap;
    }

    // 일정 상세 조회
    public Map<String, Object> getPlan(Map<String, String> reqData) {
        log.info("getPlan()");

        Map<String, Object> resultMap = new HashMap<>();

        int no = Integer.parseInt(reqData.get("no"));

        PlannerDto plannerDto =
                plannerMapper.selectPlanByNo(no);

        resultMap.put("plan", plannerDto);

        return resultMap;
    }

    // 일정 수정
    @Transactional
    public Map<String, Object> modifyPlan(PlannerDto plannerDto) {
        log.info("modifyPlan()");

        Map<String, Object> resultMap = new HashMap<>();

        int result;

        if (plannerDto.getImg_name() != null &&
                !plannerDto.getImg_name().isBlank()) {
            result = plannerMapper.updatePlanWithFile(plannerDto);
        } else {
            result = plannerMapper.updatePlanWithoutFile(plannerDto);
        }

        if (result > 0) {
            resultMap.put("result", PLAN_MODIFY_SUCCESS);
        } else {
            resultMap.put("result", PLAN_MODIFY_FAIL);
        }

        return resultMap;
    }

    // 일정 삭제
    @Transactional
    public Map<String, Object> removePlan(int no) {
        log.info("removePlan()");

        Map<String, Object> resultMap = new HashMap<>();

        int result = plannerMapper.deletePlanByNo(no);

        if (result > 0) {
            resultMap.put("result", PLAN_DELETE_SUCCESS);
        } else {
            resultMap.put("result", PLAN_DELETE_FAIL);
        }

        return resultMap;
    }

    // 오늘 일정 조회
    public Map<String, Object> getTodayPlans(String ownerId) {
        log.info("getTodayPlans()");

        LocalDate today = LocalDate.now();

        Map<String, Object> reqData = new HashMap<>();
        reqData.put("owner_id", ownerId);
        reqData.put("year", today.getYear());
        reqData.put("month", today.getMonthValue());
        reqData.put("date", today.getDayOfMonth());

        List<PlannerDto> plans =
                plannerMapper.selectTodayPlans(reqData);

        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("plans", plans);

        return resultMap;
    }
}