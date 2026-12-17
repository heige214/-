package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.StoreDtos.ShiftInfoVo;
import com.qinghe.paycloud.dto.StoreDtos.StaffStatusReq;
import com.qinghe.paycloud.dto.StoreDtos.StaffVo;
import com.qinghe.paycloud.service.StaffService;
import com.qinghe.paycloud.staff.dto.StaffRegisterRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/staff")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping
    @RequirePermission("staff:account:list")
    public Result<List<StaffVo>> list() {
        return Result.ok(staffService.list());
    }

    /** 店长开通店员账号（门店终端的「注册」入口） */
    @PostMapping("/register")
    @RequirePermission("staff:account:create")
    public Result<StaffVo> registerClerk(@Valid @RequestBody StaffRegisterRequest request) {
        return Result.ok(staffService.registerClerk(request));
    }

    @PatchMapping("/{id}/status")
    @RequirePermission("staff:account:disable")
    public Result<StaffVo> updateStatus(@PathVariable String id, @RequestBody StaffStatusReq req) {
        return Result.ok(staffService.updateStatus(id, req));
    }

    @PostMapping("/{id}/on-duty")
    @RequirePermission("staff:duty:assign")
    public Result<ShiftInfoVo> setOnDuty(@PathVariable String id) {
        return Result.ok(staffService.setOnDuty(id));
    }
}
