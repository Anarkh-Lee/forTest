package com.example.datasource.config;

import java.util.HashMap;
import java.util.Map;

public class DataSourceRegistry {
    
    private static final Map<String, DataSourceMetaInfo> REGISTRY = new HashMap<>();
    
    static {
        REGISTRY.put("master", new DataSourceMetaInfo("master", "master", "Master DataSource"));
        REGISTRY.put("beijing", new DataSourceMetaInfo("beijing", "Beijing", "Beijing Region DataSource"));
        REGISTRY.put("shanghai", new DataSourceMetaInfo("shanghai", "Shanghai", "Shanghai Region DataSource"));
        REGISTRY.put("guangzhou", new DataSourceMetaInfo("guangzhou", "Guangzhou", "Guangzhou Region DataSource"));
        REGISTRY.put("shenzhen", new DataSourceMetaInfo("shenzhen", "Shenzhen", "Shenzhen Region DataSource"));
    }
    
    public static DataSourceMetaInfo getDataSourceMetaInfo(String dataSourceKey) {
        return REGISTRY.get(dataSourceKey);
    }
    
    public static boolean contains(String dataSourceKey) {
        return REGISTRY.containsKey(dataSourceKey);
    }
    
    public static Map<String, DataSourceMetaInfo> getAllDataSources() {
        return new HashMap<>(REGISTRY);
    }
    
    public static void registerDataSource(String key, DataSourceMetaInfo metaInfo) {
        REGISTRY.put(key, metaInfo);
    }
    
}
