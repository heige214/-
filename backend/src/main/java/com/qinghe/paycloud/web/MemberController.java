package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.StoreDtos.LevelReq;
import com.qinghe.paycloud.dto.StoreDtos.MemberCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.MemberLogVo;
import com.qinghe.paycloud.dto.StoreDtos.MemberVo;
import com.qinghe.paycloud.dto.StoreDtos.RechargeReq;
import com.qinghe.paycloud.service.MemberService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    @RequirePermission("member:info:view")
    public Result<List<MemberVo>> list() {
        return Result.ok(memberService.list());
    }

    @PostMapping
    @RequirePermission("member:info:create")
    public Result<MemberVo> create(@Valid @RequestBody MemberCreateReq req) {
        return Result.ok(memberService.create(req));
    }

    @GetMapping("/{id}/logs")
    @RequirePermission("member:record:view")
    public Result<List<MemberLogVo>> logs(@PathVariable String id) {
        return Result.ok(memberService.logs(id));
    }

    @PostMapping("/{id}/recharge")
    @RequirePermission("member:balance:recharge")
    public Result<MemberVo> recharge(@PathVariable String id, @Valid @RequestBody RechargeReq req) {
        return Result.ok(memberService.recharge(id, req));
    }

    @PutMapping("/{id}/level")
    @RequirePermission("member:level:discount:edit")
    public Result<MemberVo> updateLevel(@PathVariable String id, @Valid @RequestBody LevelReq req) {
        return Result.ok(memberService.updateLevel(id, req));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("member:info:delete")
    public Result<Void> delete(@PathVariable String id) {
        memberService.delete(id);
        return Result.ok();
    }
}
