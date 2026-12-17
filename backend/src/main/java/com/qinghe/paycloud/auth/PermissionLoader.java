package com.qinghe.paycloud.auth;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.entity.*;
import com.qinghe.paycloud.mapper.*;
import org.springframework.stereotype.Component;
import java.util.*;
/** v1.2 四层权限：从 sys_user_role / sys_role / sys_role_permission 加载按端过滤的角色与权限点。 */
@Component
public class PermissionLoader {
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    public PermissionLoader(SysUserRoleMapper userRoleMapper, SysRoleMapper roleMapper,
                            SysRolePermissionMapper rolePermissionMapper) {
        this.userRoleMapper = userRoleMapper; this.roleMapper = roleMapper; this.rolePermissionMapper = rolePermissionMapper;
    }
    public List<SysUserRole> grants(String userId) {
        return userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
    }
    public List<SysRole> rolesOf(List<SysUserRole> grants, String portal) {
        if (grants.isEmpty()) return List.of();
        List<String> ids = grants.stream().map(SysUserRole::getRoleId).distinct().toList();
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .in(SysRole::getId, ids).eq(SysRole::getPortal, portal));
    }
    public Set<String> permissionsOf(List<SysRole> roles) {
        if (roles.isEmpty()) return Set.of();
        List<String> ids = roles.stream().map(SysRole::getId).distinct().toList();
        return rolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                        .in(SysRolePermission::getRoleId, ids))
                .stream().map(SysRolePermission::getPermissionId).collect(java.util.stream.Collectors.toSet());
    }
}
