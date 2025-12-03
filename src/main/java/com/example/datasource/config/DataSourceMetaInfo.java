package com.example.datasource.config;

public class DataSourceMetaInfo {
    
    private String key;
    private String city;
    private String description;
    
    public DataSourceMetaInfo(String key, String city, String description) {
        this.key = key;
        this.city = city;
        this.description = description;
    }
    
    public String getKey() {
        return key;
    }
    
    public void setKey(String key) {
        this.key = key;
    }
    
    public String getCity() {
        return city;
    }
    
    public void setCity(String city) {
        this.city = city;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    @Override
    public String toString() {
        return "DataSourceMetaInfo{" +
                "key='" + key + '\'' +
                ", city='" + city + '\'' +
                ", description='" + description + '\'' +
                '}';
    }
    
}
