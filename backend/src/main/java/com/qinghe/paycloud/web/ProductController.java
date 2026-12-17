package com.qinghe.paycloud.web;

import com.qinghe.paycloud.auth.RequirePermission;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.dto.StoreDtos.ProductCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.ProductListVo;
import com.qinghe.paycloud.dto.StoreDtos.ProductVo;
import com.qinghe.paycloud.dto.StoreDtos.SoldOutVo;
import com.qinghe.paycloud.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @RequirePermission("product:info:view")
    public Result<ProductListVo> list() {
        return Result.ok(productService.listProducts());
    }

    @PostMapping
    @RequirePermission("product:info:edit")
    public Result<ProductVo> create(@Valid @RequestBody ProductCreateReq req) {
        return Result.ok(productService.createProduct(req));
    }

    @PostMapping("/sold-out/toggle")
    @RequirePermission("product:soldout:toggle")
    public Result<SoldOutVo> toggleSoldOut() {
        return Result.ok(productService.toggleSoldOut());
    }
}
