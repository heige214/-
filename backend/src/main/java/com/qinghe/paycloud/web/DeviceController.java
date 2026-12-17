package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.StoreDtos.DeviceCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.DeviceVo;
import com.qinghe.paycloud.service.DeviceService;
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
@RequestMapping("/api/v1/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    @RequirePermission("device:view")
    public Result<List<DeviceVo>> list() {
        return Result.ok(deviceService.list());
    }

    @PostMapping
    @RequirePermission("device:info:update")
    public Result<DeviceVo> create(@Valid @RequestBody DeviceCreateReq req) {
        return Result.ok(deviceService.create(req));
    }

    @PatchMapping("/{id}/online")
    @RequirePermission("device:info:update")
    public Result<DeviceVo> toggleOnline(@PathVariable String id) {
        return Result.ok(deviceService.toggleOnline(id));
    }
}
