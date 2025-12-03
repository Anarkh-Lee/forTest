package com.example.datasource.util;

import com.example.datasource.context.DataSourceContextHolder;

public class DataSourceUtil {
    
    private static final String MASTER = "master";
    private static final String BEIJING = "beijing";
    private static final String SHANGHAI = "shanghai";
    private static final String GUANGZHOU = "guangzhou";
    private static final String SHENZHEN = "shenzhen";
    
    public static void switchToMaster() {
        DataSourceContextHolder.setDataSource(MASTER);
    }
    
    public static void switchToBeijing() {
        DataSourceContextHolder.setDataSource(BEIJING);
    }
    
    public static void switchToShanghai() {
        DataSourceContextHolder.setDataSource(SHANGHAI);
    }
    
    public static void switchToGuangzhou() {
        DataSourceContextHolder.setDataSource(GUANGZHOU);
    }
    
    public static void switchToShenzhen() {
        DataSourceContextHolder.setDataSource(SHENZHEN);
    }
    
    public static void switchByCity(String city) {
        switch (city.toLowerCase()) {
            case "beijing":
                switchToBeijing();
                break;
            case "shanghai":
                switchToShanghai();
                break;
            case "guangzhou":
                switchToGuangzhou();
                break;
            case "shenzhen":
                switchToShenzhen();
                break;
            default:
                switchToMaster();
        }
    }
    
    public static String getCurrentDataSource() {
        return DataSourceContextHolder.getDataSource();
    }
    
    public static void clearDataSource() {
        DataSourceContextHolder.clearDataSource();
    }
    
}
