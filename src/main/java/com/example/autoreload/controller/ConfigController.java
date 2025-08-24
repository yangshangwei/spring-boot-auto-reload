package com.example.autoreload.controller;

import com.example.autoreload.config.AppConfig;
import com.example.autoreload.event.ConfigRefreshedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 配置测试控制器
 * 提供接口用于查看当前配置状态，验证配置热更新功能
 * 
 * @author Qoder
 */
@RestController
@RequestMapping("/api")
@Slf4j
public class ConfigController {
    
    @Autowired
    private AppConfig appConfig;
    
    /**
     * 获取当前配置信息
     * 用于测试配置热更新是否生效
     * 
     * @return 当前配置信息
     */
    @GetMapping("/config")
    public Map<String, Object> getConfig() {
        Map<String, Object> result = new HashMap<>();
        result.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        result.put("timeout", appConfig.getTimeout());
        result.put("maxRetries", appConfig.getMaxRetries());
        result.put("name", appConfig.getName());
        result.put("version", appConfig.getVersion());
        result.put("timeoutWithUnit", appConfig.getTimeoutWithUnit());
        result.put("retryEnabled", appConfig.isRetryEnabled());
        
        log.info("返回当前配置信息：{}", result);
        return result;
    }
    
    /**
     * 获取配置详情（带更多信息）
     */
    @GetMapping("/config/detail")
    public Map<String, Object> getConfigDetail() {
        Map<String, Object> result = new HashMap<>();
        result.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        result.put("appConfig", appConfig);
        result.put("message", "配置热更新功能已启用，修改 application.yml 文件后配置将自动刷新");
        result.put("tips", "可以修改 app.timeout 或 app.maxRetries 等配置项进行测试");
        
        return result;
    }
    
    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "UP");
        result.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        result.put("feature", "配置热更新");
        result.put("description", "SpringBoot配置热更新零依赖实现");
        
        return result;
    }
    
    /**
     * 监听配置刷新事件
     * 当配置发生变化时，会自动执行此方法
     * 
     * @param event 配置刷新事件
     */
    @EventListener(ConfigRefreshedEvent.class)
    public void onConfigChange(ConfigRefreshedEvent event) {
        log.info("=== 配置变化通知 ===");
        log.info("变化时间: {}", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        log.info("变化的配置项: {}", event.getChangedKeys());
        
        // 针对特定配置变化进行处理
        event.getChangedKeys().forEach(key -> {
            switch (key) {
                case "app.timeout":
                    log.info("⚠️ 超时时间已更新为: {}ms", appConfig.getTimeout());
                    // 这里可以重新设置连接池超时时间等
                    break;
                case "app.maxRetries":
                    log.info("🔄 重试次数已更新为: {}", appConfig.getMaxRetries());
                    // 这里可以重新配置重试策略
                    break;
                case "app.name":
                    log.info("📝 应用名称已更新为: {}", appConfig.getName());
                    break;
                case "app.version":
                    log.info("🚀 应用版本已更新为: {}", appConfig.getVersion());
                    break;
                default:
                    log.info("🔧 配置项 [{}] 发生变化", key);
                    break;
            }
        });
        
        log.info("=== 配置变化处理完成 ===");
    }
    
    /**
     * 手动触发配置刷新（用于测试）
     */
    @GetMapping("/config/refresh")
    public Map<String, Object> manualRefresh() {
        Map<String, Object> result = new HashMap<>();
        result.put("message", "手动刷新配置功能暂未实现，配置会自动监听文件变化");
        result.put("tip", "请直接修改 application.yml 文件，系统会自动检测并刷新配置");
        result.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        
        return result;
    }
}