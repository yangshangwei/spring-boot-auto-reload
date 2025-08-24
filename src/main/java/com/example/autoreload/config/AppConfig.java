package com.example.autoreload.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 应用配置类
 * 使用@ConfigurationProperties绑定配置文件中的属性
 * 支持配置热更新，无需重启应用
 * 
 * @author Qoder
 */
@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppConfig {
    
    /**
     * 接口超时时间（毫秒）
     * 默认值：3000ms（3秒）
     */
    private int timeout = 3000;
    
    /**
     * 最大重试次数
     * 默认值：2次
     */
    private int maxRetries = 2;
    
    /**
     * 应用名称
     * 默认值：SpringBoot热更新示例
     */
    private String name = "SpringBoot热更新示例";
    
    /**
     * 应用版本
     * 默认值：1.0.0
     */
    private String version = "1.0.0";
    
    /**
     * 获取超时时间的字符串表示（带单位）
     */
    public String getTimeoutWithUnit() {
        return timeout + "ms";
    }
    
    /**
     * 检查是否启用重试
     */
    public boolean isRetryEnabled() {
        return maxRetries > 0;
    }
}