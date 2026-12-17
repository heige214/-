package com.qinghe.paycloud.config;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.qinghe.paycloud.auth.AuthContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.Set;
/** 第3层租户隔离：SQL 层强制注入 tenant_id，不依赖开发者手写 WHERE。
 *  系统级/关联表忽略（与 v1.2 DDL 末尾说明一致）。 */
@Configuration
public class TenantConfig {
    private static final Set<String> IGNORE = Set.of(
        "sys_tenant","sys_permission","sys_role","sys_role_permission","sys_sod_constraint",
        "sys_approval_group","sys_approval_group_member",
        "sys_user","sys_user_role","login_logs"
    );
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        TenantLineHandler handler = new TenantLineHandler() {
            @Override public Expression getTenantId() {
                String tenant = AuthContext.get() == null ? null : AuthContext.get().getTenantId();
                return new StringValue(tenant == null ? "" : tenant);
            }
            @Override public String getTenantIdColumn() { return "tenant_id"; }
            @Override public boolean ignoreTable(String tableName) { return IGNORE.contains(tableName.toLowerCase()); }
        };
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(handler));
        return interceptor;
    }
}
