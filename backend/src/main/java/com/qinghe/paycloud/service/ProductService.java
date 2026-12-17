package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.qinghe.paycloud.auth.CurrentUser;
import com.qinghe.paycloud.common.Access;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.ProductCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.ProductListVo;
import com.qinghe.paycloud.dto.StoreDtos.ProductVo;
import com.qinghe.paycloud.dto.StoreDtos.SoldOutVo;
import com.qinghe.paycloud.entity.Product;
import com.qinghe.paycloud.entity.ProductStore;
import com.qinghe.paycloud.entity.Store;
import com.qinghe.paycloud.mapper.ProductMapper;
import com.qinghe.paycloud.mapper.ProductStoreMapper;
import com.qinghe.paycloud.mapper.StoreMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final ProductStoreMapper productStoreMapper;
    private final StoreMapper storeMapper;
    private final AuditService auditService;

    public ProductService(ProductMapper productMapper, ProductStoreMapper productStoreMapper,
                          StoreMapper storeMapper, AuditService auditService) {
        this.productMapper = productMapper;
        this.productStoreMapper = productStoreMapper;
        this.storeMapper = storeMapper;
        this.auditService = auditService;
    }

    public ProductListVo listProducts() {
        CurrentUser current = Access.require();
        Store store = storeMapper.selectById(current.storeId());
        boolean soldOut = store != null && LocalDate.now().equals(store.getSoldOutDate());

        List<String> productIds = productStoreMapper.selectList(new LambdaQueryWrapper<ProductStore>()
                        .eq(ProductStore::getTenantId, current.tenantId())
                        .eq(ProductStore::getStoreId, current.storeId())
                        .eq(ProductStore::getStatus, 1))
                .stream().map(ProductStore::getProductId).toList();
        List<ProductVo> vos = List.of();
        if (!productIds.isEmpty()) {
            List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                    .eq(Product::getTenantId, current.tenantId())
                    .in(Product::getId, productIds)
                    .eq(Product::getStatus, "ON")
                    .orderByAsc(Product::getSortNo)
                    .orderByAsc(Product::getId));
            vos = products.stream()
                    .map(p -> new ProductVo(p.getId(), p.getName(), p.getPrice(), p.getColor() == null ? "" : p.getColor()))
                    .toList();
        }
        return new ProductListVo(soldOut, vos);
    }

    /** 店长添加商品：租户内名称唯一，默认上架，并绑定到当前门店 */
    @Transactional
    public ProductVo createProduct(ProductCreateReq req) {
        CurrentUser current = Access.requirePerm("product:info:create", "仅店长可添加商品");
        String name = req.name().trim();
        Long exists = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getTenantId, current.tenantId())
                .eq(Product::getName, name));
        if (exists != null && exists > 0) {
            throw new BizException(30005, "商品名称已存在");
        }
        String color = req.color() == null || req.color().isBlank() ? "#cfe0c3" : req.color().trim();
        if (!color.matches("^#[0-9a-fA-F]{6}$")) {
            throw new BizException(10001, "色块格式不正确");
        }
        Long count = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getTenantId, current.tenantId()));
        LocalDateTime now = LocalDateTime.now();
        Product product = new Product();
        product.setId(TimeUtil.newId("p"));
        product.setTenantId(current.tenantId());
        product.setName(name);
        product.setCategory("茶饮");
        product.setPrice(req.price());
        product.setColor(color);
        product.setSortNo((count == null ? 0 : count.intValue()) + 1);
        product.setStatus("ON");
        product.setCreatedAt(now);
        productMapper.insert(product);

        ProductStore link = new ProductStore();
        link.setId(TimeUtil.newId("ps"));
        link.setTenantId(current.tenantId());
        link.setProductId(product.getId());
        link.setStoreId(current.storeId());
        link.setStatus(1);
        link.setCreatedAt(now);
        productStoreMapper.insert(link);

        auditService.record("PRODUCT_CREATE", "product", product.getId(), Map.of("name", name, "price", req.price()));
        return new ProductVo(product.getId(), product.getName(), product.getPrice(), product.getColor());
    }

    /** 本店今日售罄开关（门店级，stores.sold_out_date = 当天则全店停单） */
    @Transactional
    public SoldOutVo toggleSoldOut() {
        CurrentUser current = Access.requirePerm("product:soldout:toggle", "仅店长可标记本店今日售罄");
        Store store = storeMapper.selectById(current.storeId());
        if (store == null) {
            throw new BizException(30000, "门店不存在");
        }
        boolean currentlySoldOut = LocalDate.now().equals(store.getSoldOutDate());
        LocalDate next = currentlySoldOut ? null : LocalDate.now();
        storeMapper.update(null, new LambdaUpdateWrapper<Store>()
                .eq(Store::getId, store.getId())
                .eq(Store::getTenantId, current.tenantId())
                .set(Store::getSoldOutDate, next));
        auditService.record("SOLD_OUT_TOGGLE", "store", store.getId(), Map.of("soldOut", !currentlySoldOut));
        return new SoldOutVo(!currentlySoldOut);
    }
}
