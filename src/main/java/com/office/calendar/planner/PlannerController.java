package com.office.calendar.planner;

import com.office.calendar.planner.util.UploadFileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Controller
@RequestMapping("/planner")
public class PlannerController {

    private final PlannerService plannerService;
    private final UploadFileService uploadFileService;

    public PlannerController(PlannerService plannerService,
                             UploadFileService uploadFileService) {
        log.info("DEFAULT CONSTRUCTOR");
        this.plannerService = plannerService;
        this.uploadFileService = uploadFileService;

    }

    @GetMapping({"", "/"})
    public String home() {
        log.info("home()");

        String nextPage = "planner/home";

        return nextPage;

    }

    // 일정 등록 하기
    @PostMapping("/plan")
    public ResponseEntity<Map<String, Object>> writePlan(PlannerDto plannerDto,
                                                         @RequestParam(value = "file", required = false) MultipartFile file,
                                                          Principal principal) {
        log.info("writePlan()");

        String signInedMemberID = principal.getName();
        plannerDto.setOwner_id(signInedMemberID);
        plannerDto.setOri_owner_id(signInedMemberID);

        if (file != null && !file.isEmpty()) {
            String savedFileName = uploadFileService.upload(signInedMemberID, file);

            if (savedFileName == null) {
                Map<String, Object> errorMap = new HashMap<>();
                errorMap.put("message", "File upload failed.");
                return ResponseEntity.badRequest().body(errorMap);
            }

            plannerDto.setImg_name(savedFileName);
        }

        return ResponseEntity.ok(plannerService.writePlan(plannerDto));

    }

    // 일정들 가져오기
    @GetMapping("/plans")
    public ResponseEntity<Map<String, Object>> getPlans(@RequestParam Map<String, Object> reqData,
                                                        Principal principal) {
        log.info("getPlans()");

        String signInedMemberID = principal.getName();
        reqData.put("owner_id", signInedMemberID);

        Map<String, Object> resultMap = plannerService.getPlans(reqData);

        return ResponseEntity.ok(resultMap);

    }

    // 일정 가져오기
    @GetMapping("/plan")
    public ResponseEntity<Map<String, Object>> getPlan(@RequestParam Map<String, String> reqData) {
        log.info("getPlan()");

        Map<String, Object> resultMap = plannerService.getPlan(reqData);

        return ResponseEntity.ok(resultMap);

    }

    // 일정 수정 하기
    @PutMapping("/plan/{no}")
    public ResponseEntity<Map<String, Object>> modifyPlan(@PathVariable("no") int no,
                                                          PlannerDto plannerDto,
                                                          @RequestParam(value = "file", required = false) MultipartFile file,
                                                          Principal principal) {
        log.info("modifyPlan()");

        plannerDto.setNo(no);
        if (file != null) {
            String signInedMemberID = principal.getName();
            String savedFileName = uploadFileService.upload(signInedMemberID, file);
            if (savedFileName != null) {
                plannerDto.setImg_name(savedFileName);
                plannerDto.setOwner_id(signInedMemberID);
                return ResponseEntity.ok(plannerService.modifyPlan(plannerDto));

            } else {
                // return 400 OK
                Map<String, Object> errorMap = new HashMap<>();
                errorMap.put("message", "File upload filed.");
                return ResponseEntity.badRequest().body(errorMap);

            }

        } else {
            return ResponseEntity.ok(plannerService.modifyPlan(plannerDto));

        }

    }

    // 일정 삭제 하기
    @DeleteMapping("/plan/{no}")
    public ResponseEntity<Map<String, Object>> removePlan(@PathVariable("no") int no) {
        log.info("removePlan()");

        Map<String, Object> resultMap =
                plannerService.removePlan(no);

        return ResponseEntity.ok(resultMap);

    }

    //오늘 일정
    @GetMapping("/today")
    public String today() {
        log.info("today()");

        return "planner/today";
    }

    @GetMapping("/today/plans")
    public ResponseEntity<Map<String, Object>> getTodayPlans(Principal principal) {
        log.info("getTodayPlans()");

        String signInedMemberID = principal.getName();

        Map<String, Object> resultMap =
                plannerService.getTodayPlans(signInedMemberID);

        return ResponseEntity.ok(resultMap);
    }

}
