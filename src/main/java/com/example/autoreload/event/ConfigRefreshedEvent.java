package com.example.autoreload.event;

import org.springframework.context.ApplicationEvent;

import java.util.Set;

/**
 * 配置刷新事件
 * 当配置文件发生变化并完成刷新后，会发布此事件
 * 
 * @author Qoder
 */
public class ConfigRefreshedEvent extends ApplicationEvent {
    
    private final Set<String> changedKeys;
    
    public ConfigRefreshedEvent(Object source, Set<String> changedKeys) {
        super(source);
        this.changedKeys = changedKeys;
    }
    
    /**
     * 获取发生变化的配置项键名
     * 
     * @return 变化的配置键集合
     */
    public Set<String> getChangedKeys() {
        return changedKeys;
    }
}