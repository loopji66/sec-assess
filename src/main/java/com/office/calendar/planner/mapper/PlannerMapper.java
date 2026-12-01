package com.office.calendar.planner.mapper;

import com.office.calendar.planner.PlannerDto;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface PlannerMapper {

    int insertPlan(PlannerDto plannerDto);

    List<PlannerDto> selectPlansByMonth(Map<String, Object> reqData);

    List<PlannerDto> selectTodayPlans(Map<String, Object> reqData);

    PlannerDto selectPlanByNo(int no);

    int updatePlanWithFile(PlannerDto plannerDto);

    int updatePlanWithoutFile(PlannerDto plannerDto);

    int deletePlanByNo(int no);

    int updatePlanOriNo(PlannerDto plannerDto);

    List<PlannerDto> selectUploadFiles();
}