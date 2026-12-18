package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.MemberItemVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.MemberLevelVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.PageVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.ProductItemVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.ProductStoreVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.WalletTransactionVo;
import com.qinghe.paycloud.entity.Member;
import com.qinghe.paycloud.entity.MemberLevel;
import com.qinghe.paycloud.entity.MemberLog;
import com.qinghe.paycloud.entity.Product;
import com.qinghe.paycloud.entity.ProductStore;
import com.qinghe.paycloud.entity.Store;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.mapper.MemberLevelMapper;
import com.qinghe.paycloud.mapper.MemberLogMapper;
import com.qinghe.paycloud.mapper.MemberMapper;
import com.qinghe.paycloud.mapper.ProductMapper;
import com.qinghe.paycloud.mapper.ProductStoreMapper;
import com.qinghe.paycloud.mapper.StoreMapper;
import com.qinghe.paycloud.mapper.StoreOrderMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 管理后台 · 08 会员与商品（只读）。
 * 租户隔离由 TenantConfig 在 SQL 层自动注入 tenant_id；管理员 storeId 可空，不按门店写死。
 * 不改动门店端 MemberService / ProductService / StoreDtos，仅只读复用实体与 Mapper。
 */
@Service
public class AdminMemberProductService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final MemberMapper memberMapper;
    private final MemberLevelMapper memberLevelMapper;
    private final MemberLogMapper memberLogMapper;
    private final StoreMapper storeMapper;
    private final StoreOrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final ProductStoreMapper productStoreMapper;

    public AdminMemberProductService(MemberMapper memberMapper, MemberLevelMapper memberLevelMapper,
                                     MemberLogMapper memberLogMapper, StoreMapper storeMapper,
                                     StoreOrderMapper orderMapper, ProductMapper productMapper,
                                     ProductStoreMapper productStoreMapper) {
        this.memberMapper = memberMapper;
        this.memberLevelMapper = memberLevelMapper;
        this.memberLogMapper = memberLogMapper;
        this.storeMapper = storeMapper;
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.productStoreMapper = productStoreMapper;
    }

    // ---------------- 会员 ----------------

    public PageVo<MemberItemVo> listMembers(String keyword, String levelId, Integer status,
                                            Integer page, Integer pageSize) {
        int p = normalizePage(page);
        int size = normalizePageSize(pageSize);
        if (status != null && status != 0 && status != 1) {
            throw new BizException(10001, "会员状态仅支持 0 或 1");
        }

        LambdaQueryWrapper<Member> wrapper = new LambdaQueryWrapper<>();
        String kw = trimToNull(keyword);
        if (kw != null) {
            wrapper.and(q -> q.like(Member::getName, kw)
                    .or().like(Member::getPhone, kw)
                    .or().like(Member::getMemberNo, kw));
        }
        String level = trimToNull(levelId);
        if (level != null) {
            String legacy = legacyLevelCode(level);
            if (legacy != null && !legacy.equals(level)) {
                wrapper.and(q -> q.eq(Member::getLevel, level).or().eq(Member::getLevel, legacy));
            } else {
                wrapper.eq(Member::getLevel, level);
            }
        }
        if (status != null) {
            wrapper.eq(Member::getStatus, status);
        }

        Long totalValue = memberMapper.selectCount(wrapper);
        long total = totalValue == null ? 0 : totalValue;

        wrapper.orderByDesc(Member::getCreatedAt).orderByAsc(Member::getId);
        wrapper.last("LIMIT " + size + " OFFSET " + ((long) (p - 1) * size));
        List<Member> rows = memberMapper.selectList(wrapper);

        Map<String, MemberLevel> levels = loadLevels(rows.stream().map(Member::getLevel).toList());
        Map<String, Store> stores = loadStores(rows.stream().map(Member::getStoreId).toList());

        List<MemberItemVo> list = rows.stream().map(m -> {
            MemberLevel lv = m.getLevel() == null ? null : levels.get(m.getLevel());
            Store store = m.getStoreId() == null ? null : stores.get(m.getStoreId());
            return new MemberItemVo(
                    m.getId(), m.getMemberNo(), m.getName(), m.getPhone(),
                    m.getLevel(), levelName(lv, m.getLevel()), discountRate(lv, m.getLevel()),
                    m.getStoreId(), store == null ? null : store.getName(),
                    m.getBalance() == null ? 0 : m.getBalance(),
                    m.getTotalConsumed() == null ? 0 : m.getTotalConsumed(),
                    m.getStatus() == null ? 0 : m.getStatus(),
                    TimeUtil.fmt(m.getCreatedAt())
            );
        }).toList();
        return new PageVo<>(list, total, p, size);
    }

    public List<MemberLevelVo> listMemberLevels() {
        List<MemberLevel> levels = memberLevelMapper.selectList(new LambdaQueryWrapper<MemberLevel>()
                .orderByDesc(MemberLevel::getDiscountRate)
                .orderByAsc(MemberLevel::getId));
        return levels.stream()
                .map(l -> new MemberLevelVo(l.getId(), l.getName(), l.getDiscountRate(), l.getUpgradeCondition()))
                .toList();
    }

    public List<WalletTransactionVo> walletTransactions(String memberId) {
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BizException(30004, "会员不存在");
        }
        List<MemberLog> logs = memberLogMapper.selectList(new LambdaQueryWrapper<MemberLog>()
                .eq(MemberLog::getMemberId, member.getId())
                .orderByDesc(MemberLog::getCreatedAt)
                .orderByDesc(MemberLog::getId));
        Map<String, String> orderNos = loadOrderNos(logs.stream().map(MemberLog::getOrderId).toList());
        return logs.stream().map(l -> new WalletTransactionVo(
                l.getId(),
                l.getType(),
                typeLabel(l.getType()),
                signedAmount(l.getType(), l.getAmount()),
                l.getBalanceAfter() == null ? 0 : l.getBalanceAfter(),
                l.getOrderId(),
                l.getOrderId() == null ? null : orderNos.get(l.getOrderId()),
                TimeUtil.fmt(l.getCreatedAt())
        )).toList();
    }

    // ---------------- 商品 ----------------

    public PageVo<ProductItemVo> listProducts(String keyword, String status, Integer page, Integer pageSize) {
        int p = normalizePage(page);
        int size = normalizePageSize(pageSize);

        String kw = trimToNull(keyword);
        String st = trimToNull(status);
        String upperStatus = null;
        if (st != null) {
            upperStatus = st.toUpperCase();
            if (!"ON".equals(upperStatus) && !"OFF".equals(upperStatus)) {
                throw new BizException(10001, "商品状态仅支持 ON / OFF");
            }
        }

        LambdaQueryWrapper<Product> countWrapper = new LambdaQueryWrapper<>();
        if (kw != null) {
            countWrapper.like(Product::getName, kw);
        }
        if (upperStatus != null) {
            countWrapper.eq(Product::getStatus, upperStatus);
        }
        Long totalValue = productMapper.selectCount(countWrapper);
        long total = totalValue == null ? 0 : totalValue;

        // 现有 Product 实体未映射 category 列；不改共享实体，显式列出列再 selectMaps（租户条件仍由拦截器注入）
        QueryWrapper<Product> listWrapper = new QueryWrapper<>();
        if (kw != null) {
            listWrapper.like("name", kw);
        }
        if (upperStatus != null) {
            listWrapper.eq("status", upperStatus);
        }
        listWrapper.select("id", "name", "category", "price", "color", "sort_no", "spec", "image_url", "status", "created_at")
                .orderByAsc("sort_no").orderByAsc("id")
                .last("LIMIT " + size + " OFFSET " + ((long) (p - 1) * size));
        List<Map<String, Object>> rows = productMapper.selectMaps(listWrapper);

        List<ProductItemVo> list = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            list.add(new ProductItemVo(
                    str(row.get("id")),
                    str(row.get("name")),
                    strOrEmpty(row.get("category")),
                    toLong(row.get("price")),
                    strOrEmpty(row.get("color")),
                    toInt(row.get("sort_no")),
                    strOrEmpty(row.get("spec")),
                    strOrEmpty(row.get("image_url")),
                    str(row.get("status")),
                    formatValue(row.get("created_at"))
            ));
        }
        return new PageVo<>(list, total, p, size);
    }

    public List<ProductStoreVo> productStores(String productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(30005, "商品不存在");
        }
        List<ProductStore> links = productStoreMapper.selectList(new LambdaQueryWrapper<ProductStore>()
                .eq(ProductStore::getProductId, product.getId())
                .orderByAsc(ProductStore::getStoreId));
        Map<String, Store> stores = loadStores(links.stream().map(ProductStore::getStoreId).toList());
        return links.stream().map(link -> {
            Store store = stores.get(link.getStoreId());
            return new ProductStoreVo(
                    product.getId(),
                    link.getStoreId(),
                    store == null ? null : store.getCode(),
                    store == null ? null : store.getName(),
                    link.getStatus() == null ? 0 : link.getStatus()
            );
        }).toList();
    }

    // ---------------- 内部辅助 ----------------

    private Map<String, MemberLevel> loadLevels(Collection<String> ids) {
        List<String> distinct = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        List<MemberLevel> levels = memberLevelMapper.selectList(new LambdaQueryWrapper<MemberLevel>()
                .in(MemberLevel::getId, distinct));
        Map<String, MemberLevel> map = new HashMap<>();
        for (MemberLevel l : levels) {
            map.put(l.getId(), l);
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

    private Map<String, String> loadOrderNos(Collection<String> orderIds) {
        List<String> distinct = orderIds.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        List<StoreOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<StoreOrder>()
                .in(StoreOrder::getId, distinct));
        Map<String, String> map = new HashMap<>();
        for (StoreOrder o : orders) {
            map.put(o.getId(), o.getOrderNo());
        }
        return map;
    }

    /** 兼容门店端旧等级编码（NORMAL / SILVER / GOLD）与 member_levels.id（ML_*） */
    private static String levelName(MemberLevel level, String levelId) {
        if (level != null && level.getName() != null) {
            return level.getName();
        }
        String legacy = legacyLevelCode(levelId);
        if (legacy == null) {
            return levelId == null ? null : levelId;
        }
        return switch (legacy) {
            case "GOLD" -> "金卡";
            case "SILVER" -> "银卡";
            default -> "普通";
        };
    }

    private static Integer discountRate(MemberLevel level, String levelId) {
        if (level != null && level.getDiscountRate() != null) {
            return level.getDiscountRate();
        }
        String legacy = legacyLevelCode(levelId);
        if (legacy == null) {
            return null;
        }
        return switch (legacy) {
            case "GOLD" -> 90;
            case "SILVER" -> 95;
            default -> 100;
        };
    }

    private static String legacyLevelCode(String levelId) {
        if (levelId == null) {
            return null;
        }
        String key = levelId.trim().toUpperCase();
        if (key.isEmpty()) {
            return null;
        }
        if (key.contains("GOLD")) {
            return "GOLD";
        }
        if (key.contains("SILVER")) {
            return "SILVER";
        }
        if (key.contains("NORMAL")) {
            return "NORMAL";
        }
        return null;
    }

    /** 储值流水统一带符号：消费为负、充值/退款冲正为正（兼容库内两种记法） */
    private static long signedAmount(String type, Long amount) {
        long raw = amount == null ? 0 : amount;
        if (type == null) {
            return raw;
        }
        return switch (type) {
            case "CONSUME" -> -Math.abs(raw);
            case "RECHARGE", "REFUND_REVERSE" -> Math.abs(raw);
            default -> raw;
        };
    }

    private static String typeLabel(String type) {
        if (type == null) {
            return "";
        }
        return switch (type) {
            case "RECHARGE" -> "充值";
            case "CONSUME" -> "消费";
            case "REFUND_REVERSE" -> "退款冲正";
            default -> type;
        };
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

    private static String strOrEmpty(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static long toLong(Object value) {
        if (value instanceof Number n) {
            return n.longValue();
        }
        return value == null ? 0 : Long.parseLong(String.valueOf(value));
    }

    private static int toInt(Object value) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        return value == null ? 0 : Integer.parseInt(String.valueOf(value));
    }

    private static String formatValue(Object value) {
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
