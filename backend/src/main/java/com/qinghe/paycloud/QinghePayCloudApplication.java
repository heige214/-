package com.qinghe.paycloud;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.qinghe.paycloud.mapper")
public class QinghePayCloudApplication {

    public static void main(String[] args) {
        SpringApplication.run(QinghePayCloudApplication.class, args);
    }
}
