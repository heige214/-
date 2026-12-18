package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.DeviceItemVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.PageVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.StoreDetailVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.StoreItemVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.StoreMemberVo;
import com.qinghe.paycloud.dto.AdminStoreTerminalDtos.TerminalEventVo;
import com.qinghe.paycloud.entity.Device;
import com.qinghe.paycloud.entity.Store;
import com.qinghe.paycloud.entity.StoreMember;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.entity.StoreStaff;
import com.qinghe.paycloud.entity.TerminalEvent;
import com.qinghe.paycloud.mapper.DeviceMapper;
import com.qinghe.paycloud.mapper.StoreMapper;
import com.qinghe.paycloud.mapper.StoreMemberMapper;
import com.qinghe.paycloud.mapper.StoreOrderMapper;
import com.qinghe.paycloud.mapper.StoreStaffMapper;
import com.qinghe.paycloud.mapper.TerminalEventMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 管理后台 · 07 门店与终端（只读）。
 * 租户隔离由 TenantConfig 在 SQL 层自动注入 tenant_id；管理员 storeId 可空，不按门店写死。
 * 不改动门店端 DeviceService / StaffService / StoreDtos，仅只读复用实体与 Mapper。
 */
@Service
public class AdminStoreTerminalService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    /** 门店列显式清单：Store 实体未映射 status 列（exist=false），只读查询走 selectMaps */
    private static final String[] STORE_COLUMNS = {
            "id", "code", "name", "type", "address", "region_id", "status", "sold_out_date", "today_amount", "created_at"
    };

    private final StoreMapper storeMapper;
    private final DeviceMapper deviceMapper;
    private final StoreStaffMapper staffMapper;
    private final StoreMemberMapper storeMemberMapper;
    private final TerminalEventMapper terminalEventMapper;
    private final StoreOrderMapper orderMapper;

    public AdminStoreTerminalService(StoreMapper storeMapper, DeviceMapper deviceMapper,
                                     StoreStaffMapper staffMapper, StoreMemberMapper storeMemberMapper,
                                     TerminalEventMapper terminalEventMapper, StoreOrderMapper orderMapper) {
        this.storeMapper = storeMapper;
        this.deviceMapper = deviceMapper;
        this.staffMapper = staffMapper;
        this.storeMemberMapper = storeMemberMapper;
        this.terminalEventMapper = terminalEventMapper;
        this.orderMapper = orderMapper;
    }

    // ---------------- 门店 ----------------

    public PageVo<StoreItemVo> listStores(String keyword, String status, Integer page, Integer pageSize) {
        int p = normalizePage(page);
        int size = normalizePageSize(pageSize);

        String kw = trimToNull(keyword);
        String st = trimToNull(status);
        String upperStatus = null;
        if (st != null) {
            upperStatus = st.toUpperCase();
            if (!"OPEN".equals(upperStatus) && !"CLOSED".equals(upperStatus) && !"SUSPENDED".equals(upperStatus)) {
                throw new BizException(10001, "门店状态仅支持 OPEN / CLOSED / SUSPENDED");
            }
        }

        // Store 实体 status 标记 exist=false，条件与列均用原始列名
        QueryWrapper<Store> countWrapper = new QueryWrapper<>();
        if (kw != null) {
            countWrapper.and(q -> q.like("code", kw).or().like("name", kw));
        }
        if (upperStatus != null) {
            countWrapper.eq("status", upperStatus);
        }
        Long totalValue = storeMapper.selectCount(countWrapper);
        long total = totalValue == null ? 0 : totalValue;

        QueryWrapper<Store> listWrapper = new QueryWrapper<>();
        if (kw != null) {
            listWrapper.and(q -> q.like("code", kw).or().like("name", kw));
        }
        if (upperStatus != null) {
            listWrapper.eq("status", upperStatus);
        }
        listWrapper.select(STORE_COLUMNS)
                .orderByAsc("id")
                .last("LIMIT " + size + " OFFSET " + ((long) (p - 1) * size));
        List<Map<String, Object>> rows = storeMapper.selectMaps(listWrapper);

        List<StoreItemVo> list = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            list.add(new StoreItemVo(
                    str(row.get("id")),
                    str(row.get("code")),
                    str(row.get("name")),
                    str(row.get("type")),
                    str(row.get("address")),
                    str(row.get("region_id")),
                    str(row.get("status")),
                    formatDate(row.get("sold_out_date")),
                    toLong(row.get("today_amount")),
                    formatDateTime(row.get("created_at"))
            ));
        }
        return new PageVo<>(list, total, p, size);
    }

    public StoreDetailVo storeDetail(String id) {
        Map<String, Object> row = requireStoreRow(id);
        String storeId = str(row.get("id"));

        Long orderCount = orderMapper.selectCount(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getStoreId, storeId));
        Long memberCount = storeMemberMapper.selectCount(new LambdaQueryWrapper<StoreMember>()
                .eq(StoreMember::getStoreId, storeId));
        Long deviceCount = deviceMapper.selectCount(new LambdaQueryWrapper<Device>()
                .eq(Device::getStoreId, storeId));

        return new StoreDetailVo(
                storeId,
                str(row.get("code")),
                str(row.get("name")),
                str(row.get("type")),
                str(row.get("address")),
                str(row.get("region_id")),
                str(row.get("status")),
                formatDate(row.get("sold_out_date")),
                toLong(row.get("today_amount")),
                formatDateTime(row.get("created_at")),
                orderCount == null ? 0 : orderCount,
                memberCount == null ? 0 : memberCount,
                deviceCount == null ? 0 : deviceCount
        );
    }

    public PageVo<StoreMemberVo> listStoreMembers(String storeId, Integer page, Integer pageSize) {
        requireStoreRow(storeId);
        int p = normalizePage(page);
        int size = normalizePageSize(pageSize);

        LambdaQueryWrapper<StoreMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StoreMember::getStoreId, storeId);
        Long totalValue = storeMemberMapper.selectCount(wrapper);
        long total = totalValue == null ? 0 : totalValue;

        wrapper.orderByAsc(StoreMember::getCreatedAt).orderByAsc(StoreMember::getId)
                .last("LIMIT " + size + " OFFSET " + ((long) (p - 1) * size));
        List<StoreMember> links = storeMemberMapper.selectList(wrapper);
        Map<String, StoreStaff> users = loadUsers(links.stream().map(StoreMember::getUserId).toList());

        List<StoreMemberVo> list = links.stream().map(link -> {
            StoreStaff user = link.getUserId() == null ? null : users.get(link.getUserId());
            String createdAt = link.getCreatedAt() != null
                    ? TimeUtil.fmt(link.getCreatedAt())
                    : (user == null ? null : TimeUtil.fmt(user.getCreatedAt()));
            return new StoreMemberVo(
                    link.getUserId(),
                    user == null ? null : user.getUsername(),
                    user == null ? null : user.getName(),
                    user == null ? null : user.getPhone(),
                    link.getInStoreRole(),
                    user == null || user.getStatus() == null ? 0 : user.getStatus(),
                    createdAt
            );
        }).toList();
        return new PageVo<>(list, total, p, size);
    }

    // ---------------- 终端设备 ----------------

    public PageVo<DeviceItemVo> listDevices(String keyword, String storeId, String status, String type,
                                            Integer page, Integer pageSize) {
        int p = normalizePage(page);
        int size = normalizePageSize(pageSize);

        String kw = trimToNull(keyword);
        String sid = trimToNull(storeId);
        String st = trimToNull(status);
        String upperStatus = null;
        if (st != null) {
            upperStatus = st.toUpperCase();
            if (!"ONLINE".equals(upperStatus) && !"OFFLINE".equals(upperStatus)) {
                throw new BizException(10001, "设备状态仅支持 ONLINE / OFFLINE");
            }
        }
        String tp = trimToNull(type);
        String upperType = null;
        if (tp != null) {
            upperType = tp.toUpperCase();
            if (!"POS".equals(upperType) && !"QRCODE".equals(upperType) && !"TABLET".equals(upperType)
                    && !"PAD".equals(upperType) && !"PRINTER".equals(upperType)) {
                throw new BizException(10001, "设备类型仅支持 POS / QRCODE / TABLET / PRINTER");
            }
        }

        LambdaQueryWrapper<Device> countWrapper = new LambdaQueryWrapper<>();
        if (kw != null) {
            countWrapper.and(q -> q.like(Device::getName, kw).or().like(Device::getCode, kw));
        }
        if (sid != null) {
            countWrapper.eq(Device::getStoreId, sid);
        }
        if (upperStatus != null) {
            countWrapper.eq(Device::getStatus, upperStatus);
        }
        if (upperType != null) {
            if ("TABLET".equals(upperType) || "PAD".equals(upperType)) {
                countWrapper.in(Device::getType, List.of("TABLET", "PAD"));
            } else {
                countWrapper.eq(Device::getType, upperType);
            }
        }
        Long totalValue = deviceMapper.selectCount(countWrapper);
        long total = totalValue == null ? 0 : totalValue;

        countWrapper.orderByAsc(Device::getId)
                .last("LIMIT " + size + " OFFSET " + ((long) (p - 1) * size));
        List<Device> rows = deviceMapper.selectList(countWrapper);
        Map<String, Store> stores = loadStores(rows.stream().map(Device::getStoreId).toList());

        List<DeviceItemVo> list = rows.stream().map(d -> {
            Store store = d.getStoreId() == null ? null : stores.get(d.getStoreId());
            return new DeviceItemVo(
                    d.getId(),
                    d.getStoreId(),
                    store == null ? null : store.getName(),
                    d.getName(),
                    d.getType(),
                    d.getCode(),
                    d.getStatus(),
                    TimeUtil.fmt(d.getLastActive()),
                    TimeUtil.fmt(d.getCreatedAt())
            );
        }).toList();
        return new PageVo<>(list, total, p, size);
    }

    public List<TerminalEventVo> deviceEvents(String deviceId) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BizException(30031, "设备不存在");
        }
        List<TerminalEvent> events = terminalEventMapper.selectList(new LambdaQueryWrapper<TerminalEvent>()
                .eq(TerminalEvent::getTerminalId, device.getId())
                .orderByDesc(TerminalEvent::getCreatedAt)
                .orderByDesc(TerminalEvent::getId));
        return events.stream().map(e -> new TerminalEventVo(
                e.getId(),
                e.getEventType(),
                e.getLevel(),
                e.getDetail(),
                TimeUtil.fmt(e.getCreatedAt())
        )).toList();
    }

    // ---------------- 内部辅助 ----------------

    /** 读取门店原始行（显式列，避开 Store 实体未映射 status 的问题），不存在则抛业务错误 */
    private Map<String, Object> requireStoreRow(String id) {
        String storeId = trimToNull(id);
        if (storeId == null) {
            throw new BizException(30000, "门店不存在");
        }
        QueryWrapper<Store> wrapper = new QueryWrapper<>();
        wrapper.select(STORE_COLUMNS).eq("id", storeId).last("LIMIT 1");
        List<Map<String, Object>> rows = storeMapper.selectMaps(wrapper);
        if (rows == null || rows.isEmpty()) {
            throw new BizException(30000, "门店不存在");
        }
        return rows.get(0);
    }

    private Map<String, StoreStaff> loadUsers(Collection<String> ids) {
        List<String> distinct = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        List<StoreStaff> users = staffMapper.selectList(new LambdaQueryWrapper<StoreStaff>()
                .in(StoreStaff::getId, distinct));
        Map<String, StoreStaff> map = new HashMap<>();
        for (StoreStaff u : users) {
            map.put(u.getId(), u);
        }
        return map;
    }

    private Map<String, Store> loadStores(Collection<String> ids) {
        List<String> distinct = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        List<Store> stores = storeMapper.selectList(new LambdaQueryWrapper<Store>().in(Store::getId, distinct));
        Map<String, Store> map = new HashMap<>();
        for (Store s : stores) {
            map.put(s.getId(), s);
        }
        return map;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static long toLong(Object value) {
        if (value instanceof Number n) {
            return n.longValue();
        }
        return value == null ? 0 : Long.parseLong(String.valueOf(value));
    }

    private static String formatDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.time.LocalDate ld) {
            return TimeUtil.fmtDate(ld);
        }
        if (value instanceof java.sql.Date d) {
            return TimeUtil.fmtDate(d.toLocalDate());
        }
        if (value instanceof java.time.LocalDateTime ldt) {
            return TimeUtil.fmtDate(ldt.toLocalDate());
        }
        if (value instanceof java.sql.Timestamp ts) {
            return TimeUtil.fmtDate(ts.toLocalDateTime().toLocalDate());
        }
        String text = String.valueOf(value);
        return text.length() >= 10 ? text.substring(0, 10) : text;
    }

    private static String formatDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.time.LocalDateTime ldt) {
            return TimeUtil.fmt(ldt);
        }
        if (value instanceof java.sql.Timestamp ts) {
            return TimeUtil.fmt(ts.toLocalDateTime());
        }
        return String.valueOf(value);
    }

    private static int normalizePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private static int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }
}
