package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.ProductCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.ProductListVo;
import com.qinghe.paycloud.dto.StoreDtos.ProductVo;
import com.qinghe.paycloud.dto.StoreDtos.SoldOutVo;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.entity.Product;
import com.qinghe.paycloud.entity.Store;
import com.qinghe.paycloud.entity.StoreStaff;
import com.qinghe.paycloud.mapper.ProductMapper;
import com.qinghe.paycloud.mapper.StoreMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final StoreMapper storeMapper;
    private final AuditService auditService;

    public ProductService(ProductMapper productMapper, StoreMapper storeMapper, AuditService auditService) {
        this.productMapper = productMapper;
        this.storeMapper = storeMapper;
        this.auditService = auditService;
    }

    public ProductListVo listProducts() {
        StoreStaff staff = AuthContext.require();
        Store store = storeMapper.selectById(staff.getStoreId());
        boolean soldOut = store != null && LocalDate.now().equals(store.getSoldOutDate());
        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getStoreId, staff.getStoreId())
                .eq(Product::getStatus, 1)
                .orderByAsc(Product::getSortNo)
                .orderByAsc(Product::getId));
        List<ProductVo> vos = products.stream()
                .map(p -> new ProductVo(p.getId(), p.getName(), p.getPrice(), p.getColor() == null ? "" : p.getColor()))
                .toList();
        return new ProductListVo(soldOut, vos);
    }

    /** 店长添加商品：默认上架，名称本店唯一 */
    @Transactional
    public ProductVo createProduct(ProductCreateReq req) {
        StoreStaff staff = AuthContext.require();
        AuditService.requireManager(staff, "仅店长可添加商品");
        String name = req.name().trim();
        Long exists = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getStoreId, staff.getStoreId())
                .eq(Product::getName, name));
        if (exists != null && exists > 0) {
            throw new BizException(30005, "商品名称已存在");
        }
        String color = req.color() == null || req.color().isBlank() ? "#cfe0c3" : req.color().trim();
        if (!color.matches("^#[0-9a-fA-F]{6}$")) {
            throw new BizException(10001, "色块格式不正确");
        }
        Long count = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getStoreId, staff.getStoreId()));
        Product product = new Product();
        product.setId(TimeUtil.newId("p"));
        product.setStoreId(staff.getStoreId());
        product.setName(name);
        product.setPrice(req.price());
        product.setColor(color);
        product.setStatus(1);
        product.setSoldOut(0);
        product.setSortNo((count == null ? 0 : count.intValue()) + 1);
        product.setCreatedAt(java.time.LocalDateTime.now());
        productMapper.insert(product);
        auditService.record("PRODUCT_CREATE", "product", product.getId(), Map.of("name", name, "price", req.price()));
        return new ProductVo(product.getId(), product.getName(), product.getPrice(), product.getColor());
    }

    @Transactional
    public SoldOutVo toggleSoldOut() {
        StoreStaff staff = AuthContext.require();
        AuditService.requireManager(staff, "仅店长可标记本店今日售罄");
        Store store = storeMapper.selectById(staff.getStoreId());
        if (store == null) {
            throw new BizException(30000, "门店不存在");
        }
        boolean currentlySoldOut = LocalDate.now().equals(store.getSoldOutDate());
        LocalDate next = currentlySoldOut ? null : LocalDate.now();
        storeMapper.update(null, new LambdaUpdateWrapper<Store>()
                .eq(Store::getId, store.getId())
                .set(Store::getSoldOutDate, next));
        auditService.record("SOLD_OUT_TOGGLE", "store", store.getId(), Map.of("soldOut", !currentlySoldOut));
        return new SoldOutVo(!currentlySoldOut);
    }
}
