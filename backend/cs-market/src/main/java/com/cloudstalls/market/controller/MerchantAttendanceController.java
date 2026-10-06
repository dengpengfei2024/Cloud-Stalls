package com.cloudstalls.market.controller;

import com.cloudstalls.common.api.ErrorCode;
import com.cloudstalls.common.api.Result;
import com.cloudstalls.common.context.UserContext;
import com.cloudstalls.common.exception.BizException;
import com.cloudstalls.market.dto.AttendanceDayVO;
import com.cloudstalls.market.dto.LeaveRequest;
import com.cloudstalls.market.service.AttendanceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@Tag(name = "商户端-出摊")
@RestController
@RequestMapping("/api/v1/merchant")
@RequiredArgsConstructor
public class MerchantAttendanceController {

    private final AttendanceService attendanceService;

    @GetMapping("/attendance/calendar")
    public Result<List<AttendanceDayVO>> calendar(@RequestParam String month) {
        try {
            return Result.ok(attendanceService.calendar(UserContext.getUserId(), YearMonth.parse(month)));
        } catch (DateTimeParseException e) {
            throw new BizException(ErrorCode.PARAM_ERROR, "month 格式应为 yyyy-MM");
        }
    }

    @PostMapping("/attendance/check-in")
    public Result<AttendanceDayVO> checkIn() {
        return Result.ok(attendanceService.checkIn(UserContext.getUserId()));
    }

    @PostMapping("/attendance/leave")
    public Result<AttendanceDayVO> leave(@Valid @RequestBody LeaveRequest request) {
        return Result.ok(attendanceService.leave(UserContext.getUserId(), request.getDate()));
    }
}