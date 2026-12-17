package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.auth.CurrentUser;
import com.qinghe.paycloud.common.Access;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.DeviceCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.DeviceVo;
import com.qinghe.paycloud.entity.Terminal;
import com.qinghe.paycloud.mapper.TerminalMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class DeviceService {

    private final TerminalMapper terminalMapper;
    private final AuditService auditService;

    public DeviceService(TerminalMapper terminalMapper, AuditService auditService) {
        this.terminalMapper = terminalMapper;
        this.auditService = auditService;
    }

    public List<DeviceVo> list() {
        CurrentUser current = Access.require();
        List<Terminal> terminals = terminalMapper.selectList(new LambdaQueryWrapper<Terminal>()
                .eq(Terminal::getTenantId, current.tenantId())
                .eq(Terminal::getStoreId, current.storeId())
                .orderByAsc(Terminal::getId));
        return terminals.stream().map(this::toVo).toList();
    }

    @Transactional
    public DeviceVo create(DeviceCreateReq req) {
        CurrentUser current = Access.requirePerm("device:info:update", "仅店长可登记本店设备");
        String name = req.name().trim();
        String code = req.code().trim().toUpperCase();
        String type = toDbType(req.type());
        Long exists = terminalMapper.selectCount(new LambdaQueryWrapper<Terminal>()
                .eq(Terminal::getTenantId, current.tenantId())
                .eq(Terminal::getCode, code));
        if (exists != null && exists > 0) {
            throw new BizException(30030, "设备编号已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        Terminal terminal = new Terminal();
        terminal.setId(TimeUtil.newId("d"));
        terminal.setTenantId(current.tenantId());
        terminal.setStoreId(current.storeId());
        terminal.setName(name);
        terminal.setType(type);
        terminal.setCode(code);
        terminal.setStatus("ONLINE");
        terminal.setLastHeartbeatAt(now);
        terminal.setTodayTradeCount(0);
        terminal.setCreatedAt(now);
        terminalMapper.insert(terminal);
        auditService.record("DEVICE_CREATE", "terminal", terminal.getId(),
                Map.of("name", name, "code", code, "type", type));
        return toVo(terminal);
    }

    @Transactional
    public DeviceVo toggleOnline(String id) {
        CurrentUser current = Access.requirePerm("device:info:update", "仅店长可修改设备状态");
        Terminal terminal = terminalMapper.selectById(id);
        if (terminal == null || !current.tenantId().equals(terminal.getTenantId())
                || !current.storeId().equals(terminal.getStoreId())) {
            throw new BizException(30031, "设备不存在");
        }
        boolean nextOnline = !"ONLINE".equals(terminal.getStatus());
        terminal.setStatus(nextOnline ? "ONLINE" : "OFFLINE");
        terminal.setLastHeartbeatAt(LocalDateTime.now());
        terminalMapper.updateById(terminal);
        auditService.record("DEVICE_TOGGLE_ONLINE", "terminal", terminal.getId(),
                Map.of("name", terminal.getName(), "online", nextOnline));
        return toVo(terminal);
    }

    public static String toDbType(String type) {
        if (type == null) return "POS";
        return switch (type.trim()) {
            case "收款码", "QR", "QRCODE" -> "QRCODE";
            case "平板", "PAD", "TABLET" -> "TABLET";
            case "打印机", "PRINTER" -> "PRINTER";
            default -> "POS";
        };
    }

    public static String toCnType(String dbType) {
        if (dbType == null) return "POS";
        return switch (dbType) {
            case "QRCODE", "QR" -> "收款码";
            case "TABLET", "PAD" -> "平板";
            case "PRINTER" -> "打印机";
            default -> "POS";
        };
    }

    private DeviceVo toVo(Terminal t) {
        return new DeviceVo(t.getId(), t.getName(), toCnType(t.getType()), t.getCode(),
                "ONLINE".equals(t.getStatus()), TimeUtil.fmt(t.getLastHeartbeatAt()));
    }
}
