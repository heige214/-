package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.entity.MemberLevel;
import com.qinghe.paycloud.mapper.MemberLevelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 会员等级（member_levels 表）：通用/银卡/金卡 → level_id 与折扣率。
 */
@Service
public class MemberLevelService {

    private final MemberLevelMapper memberLevelMapper;

    public MemberLevelService(MemberLevelMapper memberLevelMapper) {
        this.memberLevelMapper = memberLevelMapper;
    }

    public List<MemberLevel> listLevels(String tenantId) {
        return memberLevelMapper.selectList(new LambdaQueryWrapper<MemberLevel>()
                .eq(MemberLevel::getTenantId, tenantId));
    }

    /** 输入：中文名称（普通/银卡/金卡）、level_id 或 NORMAL/SILVER/GOLD 简写 */
    public String resolveLevelId(String tenantId, String input) {
        List<MemberLevel> levels = listLevels(tenantId);
        if (levels.isEmpty()) {
            return "ML_NORMAL";
        }
        String normalized = input == null ? "" : input.trim();
        if (normalized.equalsIgnoreCase("SILVER")) normalized = "银卡";
        if (normalized.equalsIgnoreCase("GOLD")) normalized = "金卡";
        if (normalized.equalsIgnoreCase("NORMAL")) normalized = "普通";
        for (MemberLevel level : levels) {
            if (normalized.equals(level.getId()) || normalized.equals(level.getName())) {
                return level.getId();
            }
        }
        for (MemberLevel level : levels) {
            if ("普通".equals(level.getName())) {
                return level.getId();
            }
        }
        return levels.get(0).getId();
    }

    public String toCnLevel(String tenantId, String levelId) {
        if (levelId == null) {
            return "普通";
        }
        MemberLevel level = memberLevelMapper.selectById(levelId);
        if (level == null) {
            return "普通";
        }
        return level.getName();
    }

    /** 折扣率：100 → 1.0，95 → 0.95，90 → 0.9 */
    public double discountRate(String levelId) {
        if (levelId == null) {
            return 1.0;
        }
        MemberLevel level = memberLevelMapper.selectById(levelId);
        if (level == null || level.getDiscountRate() == null) {
            return 1.0;
        }
        return level.getDiscountRate() / 100.0;
    }

    public String levelName(String levelId) {
        if (levelId == null) {
            return null;
        }
        MemberLevel level = memberLevelMapper.selectById(levelId);
        return level == null ? null : level.getName();
    }

    public Integer discountPercent(String levelId) {
        if (levelId == null) {
            return 100;
        }
        MemberLevel level = memberLevelMapper.selectById(levelId);
        return level == null || level.getDiscountRate() == null ? 100 : level.getDiscountRate();
    }
}
