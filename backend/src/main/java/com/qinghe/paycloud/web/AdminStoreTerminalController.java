package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.DeviceItemVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.PageVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.StoreDetailVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.StoreItemVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.StoreMemberVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.TerminalEventVo;
import com.qinghe.paycloud.service.AdminStoreTerminalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 管理后台 · 07 门店与终端（只读） */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminStoreTerminalController {

    private final AdminStoreTerminalService adminStoreTerminalService;

    public AdminStoreTerminalController(AdminStoreTerminalService adminStoreTerminalService) {
        this.adminStoreTerminalService = adminStoreTerminalService;
    }

    @GetMapping("/stores")
    @RequirePermission("store:info:list")
    public Result<PageVo<StoreItemVo>> stores(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        requireAdminPortal();
        return Result.ok(adminStoreTerminalService.listStores(keyword, status, page, pageSize));
    }

    @GetMapping("/stores/{id}")
    @RequirePermission("store:info:list")
    public Result<StoreDetailVo> storeDetail(@PathVariable String id) {
        requireAdminPortal();
        return Result.ok(adminStoreTerminalService.storeDetail(id));
    }

    @GetMapping("/stores/{id}/members")
    @RequirePermission("org:store:member:view")
    public Result<PageVo<StoreMemberVo>> storeMembers(
            @PathVariable String id,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        requireAdminPortal();
        return Result.ok(adminStoreTerminalService.listStoreMembers(id, page, pageSize));
    }

    @GetMapping("/devices")
    @RequirePermission("device:view")
    public Result<PageVo<DeviceItemVo>> devices(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String storeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        requireAdminPortal();
        return Result.ok(adminStoreTerminalService.listDevices(keyword, storeId, status, type, page, pageSize));
    }

    @GetMapping("/devices/{id}/events")
    @RequirePermission("device:view")
    public Result<List<TerminalEventVo>> deviceEvents(@PathVariable String id) {
        requireAdminPortal();
        return Result.ok(adminStoreTerminalService.deviceEvents(id));
    }

    /** 门店端角色同样持有 device:view，管理后台只读接口仅允许 ADMIN 端访问 */
    private static void requireAdminPortal() {
        if (!"ADMIN".equals(AuthContext.require().getPortal())) {
            throw new BizException(ErrorCode.PORTAL_MISMATCH, "仅管理后台可访问");
        }
    }
}
