package com.example.autoreload.watcher;

import com.example.autoreload.config.ConfigRefreshHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.ResourceUtils;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 配置文件监听器
 * 使用Java NIO的WatchService监听配置文件变化，实现配置热更新
 * 
 * @author Qoder
 */
@Slf4j
public class ConfigFileWatcher {
    
    /**
     * 监听的配置文件路径（可通过外部配置覆盖）
     */
    private final String configPath;
    
    /**
     * 文件系统监听服务
     */
    private WatchService watchService;
    
    /**
     * 执行监听任务的线程池
     */
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "config-file-watcher");
        thread.setDaemon(true);
        return thread;
    });
    
    /**
     * 配置刷新处理器
     */
    private final ConfigRefreshHandler refreshHandler;
    
    /**
     * 上次处理时间，用于防抖
     */
    private volatile long lastProcessTime = 0;
    
    /**
     * 防抖时间：避免短时间内多次修改触发多次更新（毫秒）
     */
    private static final long EVENT_DEBOUNCE_TIME = 500;
    
    public ConfigFileWatcher(ConfigRefreshHandler refreshHandler) {
        this.refreshHandler = refreshHandler;
        // 优先使用外部配置路径，否则使用classpath下的配置文件
        String externalPath = System.getProperty("config.file.path");
        this.configPath = externalPath != null ? externalPath : "classpath:application.yml";
    }
    
    /**
     * 初始化文件监听器
     */
    @PostConstruct
    public void init() {
        try {
            startWatching();
            log.info("配置文件监听器启动成功，监听路径：{}", configPath);
        } catch (IOException e) {
            log.error("配置文件监听器启动失败", e);
        }
    }
    
    /**
     * 开始监听配置文件
     */
    private void startWatching() throws IOException {
        Path watchPath;
        String fileName;
        
        if (configPath.startsWith("classpath:")) {
            // 处理classpath路径
            String classpathFile = configPath.substring("classpath:".length());
            try {
                ClassPathResource resource = new ClassPathResource(classpathFile);
                File file = ResourceUtils.getFile(resource.getURL());
                watchPath = file.toPath().getParent();
                fileName = file.getName();
            } catch (Exception e) {
                log.warn("无法监听classpath内的文件变化，将跳过文件监听功能");
                return;
            }
        } else {
            // 处理绝对路径
            Path configFile = Paths.get(configPath);
            if (!Files.exists(configFile)) {
                log.warn("配置文件不存在：{}，跳过文件监听", configPath);
                return;
            }
            watchPath = configFile.getParent();
            fileName = configFile.getFileName().toString();
        }
        
        // 创建文件系统监听服务
        watchService = FileSystems.getDefault().newWatchService();
        
        // 注册监听事件：文件修改
        watchPath.register(watchService, StandardWatchEventKinds.ENTRY_MODIFY);
        
        // 启动监听线程
        startWatchThread(fileName);
        
        log.info("开始监听配置文件：{} (目录: {})", fileName, watchPath);
    }
    
    /**
     * 启动文件监听线程
     */
    private void startWatchThread(String targetFileName) {
        executor.submit(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    // 阻塞等待文件系统事件
                    WatchKey key = watchService.take();
                    
                    // 防抖处理：避免短时间内重复触发
                    long currentTime = System.currentTimeMillis();
                    if (currentTime - lastProcessTime < EVENT_DEBOUNCE_TIME) {
                        key.reset();
                        continue;
                    }
                    
                    // 处理文件变化事件
                    boolean shouldRefresh = processWatchEvents(key, targetFileName);
                    
                    if (shouldRefresh) {
                        log.info("检测到配置文件 {} 发生变化，开始刷新配置", targetFileName);
                        refreshHandler.refresh();
                        lastProcessTime = currentTime;
                    }
                    
                    // 重置监听键，继续监听
                    boolean valid = key.reset();
                    if (!valid) {
                        log.warn("文件监听器失效，停止监听");
                        break;
                    }
                }
            } catch (InterruptedException e) {
                log.info("配置文件监听线程被中断，停止监听");
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.error("配置文件监听过程中发生异常", e);
            }
        });
    }
    
    /**
     * 处理文件监听事件
     * 
     * @param key 监听键
     * @param targetFileName 目标文件名
     * @return 是否需要刷新配置
     */
    private boolean processWatchEvents(WatchKey key, String targetFileName) {
        for (WatchEvent<?> event : key.pollEvents()) {
            WatchEvent.Kind<?> kind = event.kind();
            
            // 忽略溢出事件
            if (kind == StandardWatchEventKinds.OVERFLOW) {
                continue;
            }
            
            // 获取发生变化的文件
            Path changedFile = (Path) event.context();
            String changedFileName = changedFile.getFileName().toString();
            
            log.debug("检测到文件变化事件：{} - {}", kind.name(), changedFileName);
            
            // 只处理目标配置文件的修改事件
            if (kind == StandardWatchEventKinds.ENTRY_MODIFY && 
                (changedFileName.equals(targetFileName) || 
                 changedFileName.equals(targetFileName + ".tmp") || // 处理编辑器临时文件
                 isConfigFileVariant(changedFileName, targetFileName))) {
                
                log.debug("目标配置文件发生修改：{}", changedFileName);
                return true;
            }
        }
        return false;
    }
    
    /**
     * 判断是否为配置文件的变体（处理编辑器创建的临时文件）
     */
    private boolean isConfigFileVariant(String changedFileName, String targetFileName) {
        // 处理一些编辑器会创建临时文件的情况
        return changedFileName.startsWith(targetFileName + ".") ||
               changedFileName.endsWith(".tmp") ||
               changedFileName.endsWith(".swp") ||
               changedFileName.contains(targetFileName);
    }
    
    /**
     * 销毁监听器，释放资源
     */
    @PreDestroy
    public void destroy() {
        log.info("正在关闭配置文件监听器...");
        
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
        
        if (watchService != null) {
            try {
                watchService.close();
            } catch (IOException e) {
                log.warn("关闭文件监听服务时发生异常", e);
            }
        }
        
        log.info("配置文件监听器已关闭");
    }
}