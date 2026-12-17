package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.StoreDtos.ConfirmShiftReq;
import com.qinghe.paycloud.dto.StoreDtos.CurrentShiftVo;
import com.qinghe.paycloud.dto.StoreDtos.DailySummaryVo;
import com.qinghe.paycloud.dto.StoreDtos.ShiftRecordVo;
import com.qinghe.paycloud.service.ShiftService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping("/current")
    @RequirePermission("shift:summary:view")
    public Result<CurrentShiftVo> current() {
        return Result.ok(shiftService.current());
    }

    @GetMapping
    @RequirePermission("shift:summary:view")
    public Result<List<ShiftRecordVo>> history() {
        return Result.ok(shiftService.history());
    }

    @GetMapping("/daily-summary")
    @RequirePermission("shift:summary:view")
    public Result<List<DailySummaryVo>> dailySummary() {
        return Result.ok(shiftService.dailySummary());
    }

    @PostMapping("/{id}/confirm")
    @RequirePermission("shift:close:confirm")
    public Result<ShiftRecordVo> confirm(@PathVariable String id, @Valid @RequestBody ConfirmShiftReq req) {
        return Result.ok(shiftService.confirm(id, req));
    }
}
