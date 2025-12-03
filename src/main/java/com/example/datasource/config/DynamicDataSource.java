package com.example.datasource.config;

import com.example.datasource.context.DataSourceContextHolder;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;
import java.util.Map;

public class DynamicDataSource extends AbstractRoutingDataSource {
    
    public DynamicDataSource(Map<Object, Object> targetDataSources, DataSource defaultDataSource) {
        setTargetDataSources(targetDataSources);
        setDefaultTargetDataSource(defaultDataSource);
        afterPropertiesSet();
    }
    
    @Override
    protected Object determineCurrentLookupKey() {
        return DataSourceContextHolder.getDataSource();
    }
    
}
