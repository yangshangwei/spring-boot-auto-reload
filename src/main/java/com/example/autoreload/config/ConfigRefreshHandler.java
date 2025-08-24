package com.example.autoreload.config;

import com.example.autoreload.event.ConfigRefreshedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConfigurationPropertiesBindingPostProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.ResourceUtils;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.*;

/**
 * 配置刷新处理器
 * 负责重新加载配置文件、更新Environment、重新绑定ConfigurationProperties Bean
 * 
 * @author Qoder
 */
@Component
@Slf4j
public class ConfigRefreshHandler implements ApplicationContextAware {
    
    @Autowired
    private ConfigurableEnvironment environment;
    
    @Autowired
    private ConfigurationPropertiesBindingPostProcessor bindingPostProcessor;
    
    private ApplicationContext applicationContext;
    
    /**
     * 执行配置刷新
     */
    public void refresh() {
        try {
            log.info("开始刷新配置...");
            
            // 1. 重新读取配置文件
            Properties properties = loadConfigFile();
            
            // 2. 更新Environment里的配置，返回变化的键
            Set<String> changedKeys = updateEnvironment(properties);
            
            // 3. 让@ConfigurationProperties Bean重新绑定
            if (!changedKeys.isEmpty()) {
                rebindConfigurationProperties(changedKeys);
                
                // 4. 发布刷新事件，方便业务处理
                applicationContext.publishEvent(new ConfigRefreshedEvent(this, changedKeys));
                
                log.info("配置刷新完成，变化项：{}", changedKeys);
            } else {
                log.info("配置无变化，跳过刷新");
            }
            
        } catch (Exception e) {
            log.error("配置刷新失败", e);
        }
    }
    
    /**
     * 读取配置文件（支持yaml格式）
     */
    private Properties loadConfigFile() throws IOException {
        Properties properties = new Properties();
        
        try {
            // 尝试加载外部配置文件
            String externalPath = System.getProperty("spring.config.location");
            if (externalPath != null) {
                log.info("使用外部配置文件：{}", externalPath);
                // 这里可以扩展支持外部文件读取
                // 为简化演示，暂时使用classpath内的文件
            }
            
            // 加载classpath下的application.yml
            ClassPathResource resource = new ClassPathResource("application.yml");
            if (resource.exists()) {
                // 使用Spring的YAML处理器
                org.springframework.beans.factory.config.YamlPropertiesFactoryBean yamlFactory = 
                    new org.springframework.beans.factory.config.YamlPropertiesFactoryBean();
                yamlFactory.setResources(resource);
                Properties yamlProps = yamlFactory.getObject();
                if (yamlProps != null) {
                    properties.putAll(yamlProps);
                }
                log.debug("成功加载配置文件，包含 {} 个配置项", properties.size());
            } else {
                throw new FileNotFoundException("配置文件 application.yml 不存在");
            }
            
        } catch (Exception e) {
            log.error("加载配置文件失败", e);
            throw new IOException("配置文件加载失败", e);
        }
        
        return properties;
    }
    
    /**
     * 更新Environment中的配置
     */
    private Set<String> updateEnvironment(Properties newProperties) {
        Set<String> changedKeys = new HashSet<>();
        
        // 查找配置源名称（通常是文件路径）
        String sourceName = null;
        for (PropertySource<?> propertySource : environment.getPropertySources()) {
            if (propertySource.getName().contains("application.yml") || 
                propertySource.getName().contains("application.yaml")) {
                sourceName = propertySource.getName();
                break;
            }
        }
        
        if (sourceName == null) {
            log.warn("未找到application.yml配置源，尝试使用默认名称");
            sourceName = "applicationConfig: [classpath:/application.yml]";
        }
        
        PropertySource<?> appConfig = environment.getPropertySources().get(sourceName);
        
        if (appConfig instanceof MapPropertySource) {
            Map<String, Object> sourceMap = new HashMap<>(((MapPropertySource) appConfig).getSource());
            
            // 检查每个配置项是否发生变化
            newProperties.forEach((key, value) -> {
                String keyStr = key.toString();
                Object oldValue = sourceMap.get(keyStr);
                
                if (!Objects.equals(oldValue, value)) {
                    changedKeys.add(keyStr);
                    log.debug("配置项变化: {} = {} -> {}", keyStr, oldValue, value);
                }
                sourceMap.put(keyStr, value);
            });
            
            // 替换Environment里的配置源
            environment.getPropertySources().replace(sourceName, 
                new MapPropertySource(sourceName, sourceMap));
        } else {
            log.warn("配置源不是MapPropertySource类型，无法动态更新: {}", 
                appConfig != null ? appConfig.getClass() : "null");
        }
        
        return changedKeys;
    }
    
    /**
     * 重新绑定所有@ConfigurationProperties Bean
     */
    private void rebindConfigurationProperties(Set<String> changedKeys) {
        String[] beanNames = applicationContext.getBeanNamesForAnnotation(ConfigurationProperties.class);
        
        for (String beanName : beanNames) {
            try {
                Object bean = applicationContext.getBean(beanName);
                // 重新处理Bean以触发属性绑定
                bindingPostProcessor.postProcessBeforeInitialization(bean, beanName);
                log.debug("重新绑定配置Bean：{}", beanName);
            } catch (Exception e) {
                log.warn("重新绑定配置Bean失败：{}", beanName, e);
            }
        }
    }
    
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }
}