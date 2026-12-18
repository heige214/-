package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.MemberItemVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.MemberLevelVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.PageVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.ProductItemVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.ProductStoreVo;
import com.qinghe.paycloud.dto.AdminMemberProductDtos.WalletTransactionVo;
import com.qinghe.paycloud.service.AdminMemberProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 管理后台 · 08 会员与商品（只读） */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminMemberProductController {

    private final AdminMemberProductService adminMemberProductService;

    public AdminMemberProductController(AdminMemberProductService adminMemberProductService) {
        this.adminMemberProductService = adminMemberProductService;
    }

    @GetMapping("/members")
    @RequirePermission("member:info:view")
    public Result<PageVo<MemberItemVo>> members(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String levelId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        requireAdminPortal();
        return Result.ok(adminMemberProductService.listMembers(keyword, levelId, status, page, pageSize));
    }

    @GetMapping("/member-levels")
    @RequirePermission("member:level:view")
    public Result<List<MemberLevelVo>> memberLevels() {
        requireAdminPortal();
        return Result.ok(adminMemberProductService.listMemberLevels());
    }

    @GetMapping("/members/{id}/wallet-transactions")
    @RequirePermission("member:record:view")
    public Result<List<WalletTransactionVo>> walletTransactions(@PathVariable String id) {
        requireAdminPortal();
        return Result.ok(adminMemberProductService.walletTransactions(id));
    }

    @GetMapping("/products")
    @RequirePermission("product:info:view")
    public Result<PageVo<ProductItemVo>> products(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize) {
        requireAdminPortal();
        return Result.ok(adminMemberProductService.listProducts(keyword, status, page, pageSize));
    }

    @GetMapping("/products/{id}/stores")
    @RequirePermission("product:store:view")
    public Result<List<ProductStoreVo>> productStores(@PathVariable String id) {
        requireAdminPortal();
        return Result.ok(adminMemberProductService.productStores(id));
    }

    /** 门店端角色同样持有 member:info:view / product:info:view，管理后台只读接口仅允许 ADMIN 端访问 */
    private static void requireAdminPortal() {
        if (!"ADMIN".equals(AuthContext.require().getPortal())) {
            throw new BizException(ErrorCode.PORTAL_MISMATCH, "仅管理后台可访问");
        }
    }
}
