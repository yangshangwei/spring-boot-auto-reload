package com.example.autoreload;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * SpringBoot配置热更新应用主启动类
 * 
 * @author Qoder
 */
@SpringBootApplication
public class AutoReloadApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(AutoReloadApplication.class, args);
    }
}