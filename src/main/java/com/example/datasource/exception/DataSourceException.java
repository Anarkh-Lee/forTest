package com.example.datasource.exception;

public class DataSourceException extends RuntimeException {
    
    private static final long serialVersionUID = 1L;
    
    private String dataSourceKey;
    
    public DataSourceException(String message) {
        super(message);
    }
    
    public DataSourceException(String message, Throwable cause) {
        super(message, cause);
    }
    
    public DataSourceException(String message, String dataSourceKey) {
        super(message);
        this.dataSourceKey = dataSourceKey;
    }
    
    public DataSourceException(String message, String dataSourceKey, Throwable cause) {
        super(message, cause);
        this.dataSourceKey = dataSourceKey;
    }
    
    public String getDataSourceKey() {
        return dataSourceKey;
    }
    
    public void setDataSourceKey(String dataSourceKey) {
        this.dataSourceKey = dataSourceKey;
    }
    
}
