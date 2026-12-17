package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.AdminReportDtos.OverviewVo;
import com.qinghe.paycloud.service.AdminReportService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 报表分析（后台只读）。全部新增，不改现有 Controller/Service/DTO。
 * 权限点：report:view（概览）、report:export（导出，独立授权）。
 */
@RestController
@RequestMapping("/api/v1/admin/reports")
public class AdminReportController {

    private final AdminReportService service;

    public AdminReportController(AdminReportService service) {
        this.service = service;
    }

    /** 概览：汇总 + 按天 + 按支付方式（默认近7天） */
    @GetMapping("/overview")
    @RequirePermission("report:view")
    public Result<OverviewVo> overview(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(service.overview(startDate, endDate));
    }

    /** 导出按天明细 CSV（独立权限点），返回 text/csv */
    @GetMapping(value = "/export", produces = "text/csv;charset=UTF-8")
    @RequirePermission("report:export")
    public String export(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return service.exportCsv(startDate, endDate);
    }
}
