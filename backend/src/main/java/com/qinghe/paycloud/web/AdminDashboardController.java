package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.AdminDashboardDtos.AdminDashboardVo;
import com.qinghe.paycloud.service.AdminDashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理后台 · 01 工作台（只读概览） */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    public AdminDashboardController(AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/dashboard")
    @RequirePermission("report:view")
    public Result<AdminDashboardVo> dashboard() {
        return Result.ok(adminDashboardService.overview());
    }
}
