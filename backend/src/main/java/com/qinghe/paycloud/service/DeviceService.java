package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.DeviceCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.DeviceVo;
import com.qinghe.paycloud.entity.Device;
import com.qinghe.paycloud.entity.StoreStaff;
import com.qinghe.paycloud.mapper.DeviceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final AuditService auditService;

    public DeviceService(DeviceMapper deviceMapper, AuditService auditService) {
        this.deviceMapper = deviceMapper;
        this.auditService = auditService;
    }

    public List<DeviceVo> list() {
        StoreStaff staff = AuthContext.require();
        List<Device> devices = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .eq(Device::getStoreId, staff.getStoreId())
                .orderByAsc(Device::getId));
        return devices.stream().map(this::toVo).toList();
    }

    @Transactional
    public DeviceVo create(DeviceCreateReq req) {
        StoreStaff staff = AuthContext.require();
        AuditService.requireManager(staff, "仅店长可登记本店设备");
        String name = req.name().trim();
        String code = req.code().trim().toUpperCase();
        String type = toDbType(req.type());
        Long exists = deviceMapper.selectCount(new LambdaQueryWrapper<Device>().eq(Device::getCode, code));
        if (exists != null && exists > 0) {
            throw new BizException(30030, "设备编号已存在");
        }
        Device device = new Device();
        device.setId(TimeUtil.newId("d"));
        device.setStoreId(staff.getStoreId());
        device.setName(name);
        device.setType(type);
        device.setCode(code);
        device.setOnline(1);
        device.setLastActive(LocalDateTime.now());
        device.setCreatedAt(LocalDateTime.now());
        deviceMapper.insert(device);
        auditService.record("DEVICE_CREATE", "device", device.getId(), Map.of("name", name, "code", code, "type", type));
        return toVo(device);
    }

    @Transactional
    public DeviceVo toggleOnline(String id) {
        StoreStaff staff = AuthContext.require();
        AuditService.requireManager(staff, "仅店长可修改设备状态");
        Device device = deviceMapper.selectById(id);
        if (device == null || !staff.getStoreId().equals(device.getStoreId())) {
            throw new BizException(30031, "设备不存在");
        }
        boolean nextOnline = device.getOnline() == null || device.getOnline() != 1;
        device.setOnline(nextOnline ? 1 : 0);
        device.setLastActive(LocalDateTime.now());
        deviceMapper.updateById(device);
        auditService.record("DEVICE_TOGGLE_ONLINE", "device", device.getId(),
                Map.of("name", device.getName(), "online", nextOnline));
        return toVo(device);
    }

    public static String toDbType(String type) {
        if (type == null) {
            return "POS";
        }
        return switch (type.trim()) {
            case "收款码", "QR" -> "QR";
            case "平板", "PAD" -> "PAD";
            case "打印机", "PRINTER" -> "PRINTER";
            default -> "POS";
        };
    }

    public static String toCnType(String dbType) {
        if (dbType == null) {
            return "POS";
        }
        return switch (dbType) {
            case "QR" -> "收款码";
            case "PAD" -> "平板";
            case "PRINTER" -> "打印机";
            default -> "POS";
        };
    }

    private DeviceVo toVo(Device d) {
        return new DeviceVo(d.getId(), d.getName(), toCnType(d.getType()), d.getCode(),
                d.getOnline() != null && d.getOnline() == 1, TimeUtil.fmt(d.getLastActive()));
    }
}
