package com.example.datasource.config;

import com.alibaba.druid.spring.boot.autoconfigure.DruidDataSourceBuilder;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class DataSourceConfig {
    
    @Bean
    @ConfigurationProperties("spring.datasource.druid.master")
    public DataSource masterDataSource() {
        return DruidDataSourceBuilder.create().build();
    }
    
    @Bean
    @ConfigurationProperties("spring.datasource.druid.beijing")
    public DataSource beijingDataSource() {
        return DruidDataSourceBuilder.create().build();
    }
    
    @Bean
    @ConfigurationProperties("spring.datasource.druid.shanghai")
    public DataSource shanghaiDataSource() {
        return DruidDataSourceBuilder.create().build();
    }
    
    @Bean
    @ConfigurationProperties("spring.datasource.druid.guangzhou")
    public DataSource guangzhouDataSource() {
        return DruidDataSourceBuilder.create().build();
    }
    
    @Bean
    @ConfigurationProperties("spring.datasource.druid.shenzhen")
    public DataSource shenzhenDataSource() {
        return DruidDataSourceBuilder.create().build();
    }
    
    @Bean
    @Primary
    public DataSource dynamicDataSource(DataSource masterDataSource,
                                        DataSource beijingDataSource,
                                        DataSource shanghaiDataSource,
                                        DataSource guangzhouDataSource,
                                        DataSource shenzhenDataSource) {
        Map<Object, Object> targetDataSources = new HashMap<>();
        targetDataSources.put("master", masterDataSource);
        targetDataSources.put("beijing", beijingDataSource);
        targetDataSources.put("shanghai", shanghaiDataSource);
        targetDataSources.put("guangzhou", guangzhouDataSource);
        targetDataSources.put("shenzhen", shenzhenDataSource);
        
        return new DynamicDataSource(targetDataSources, masterDataSource);
    }
    
}
