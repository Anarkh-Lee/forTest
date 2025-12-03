package com.example.datasource.context;

public class DataSourceContextHolder {
    
    private static final ThreadLocal<String> CONTEXT_HOLDER = new ThreadLocal<>();
    
    public static void setDataSource(String dataSourceKey) {
        CONTEXT_HOLDER.set(dataSourceKey);
    }
    
    public static String getDataSource() {
        String dataSourceKey = CONTEXT_HOLDER.get();
        return dataSourceKey == null ? "master" : dataSourceKey;
    }
    
    public static void clearDataSource() {
        CONTEXT_HOLDER.remove();
    }
    
}
