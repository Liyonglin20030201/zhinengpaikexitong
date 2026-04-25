package com.zhihuikebiao;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.zhihuikebiao.mapper")
public class ZhiHuiKeBiaoApplication {

    public static void main(String[] args) {
        SpringApplication.run(ZhiHuiKeBiaoApplication.class, args);
    }
}
