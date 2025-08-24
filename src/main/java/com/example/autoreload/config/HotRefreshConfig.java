package com.example.autoreload.config;

import com.example.autoreload.watcher.ConfigFileWatcher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 配置热更新配置类
 * 负责注册配置热更新功能相关的Bean
 * 
 * @author Qoder
 */
@Configuration
@Slf4j
public class HotRefreshConfig {
    
    /**
     * 注册配置文件监听器Bean
     * 
     * @param refreshHandler 配置刷新处理器
     * @return 配置文件监听器实例
     */
    @Bean
    public ConfigFileWatcher configFileWatcher(ConfigRefreshHandler refreshHandler) {
        log.info("正在初始化配置热更新功能...");
        return new ConfigFileWatcher(refreshHandler);
    }
}