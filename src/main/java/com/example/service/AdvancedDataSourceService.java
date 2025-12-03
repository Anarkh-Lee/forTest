package com.example.service;

import com.example.datasource.config.DataSourceMetaInfo;
import com.example.datasource.config.DataSourceRegistry;
import com.example.datasource.exception.DataSourceException;
import com.example.datasource.util.DataSourceUtil;
import com.example.entity.User;
import com.example.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class AdvancedDataSourceService {
    
    @Autowired
    private UserRepository userRepository;
    
    public User getUserFromCityWithValidation(String city, Long userId) {
        if (city == null || city.isEmpty()) {
            throw new DataSourceException("City cannot be null or empty", "");
        }
        
        if (!DataSourceRegistry.contains(city)) {
            throw new DataSourceException(
                "Invalid city: " + city + ". Available cities: " + 
                DataSourceRegistry.getAllDataSources().keySet(),
                city
            );
        }
        
        DataSourceUtil.switchByCity(city);
        try {
            Optional<User> user = userRepository.findById(userId);
            return user.orElse(null);
        } catch (Exception e) {
            throw new DataSourceException(
                "Failed to query user from datasource: " + city,
                city,
                e
            );
        } finally {
            DataSourceUtil.clearDataSource();
        }
    }
    
    public Map<String, User> getUserFromMultipleCitiesWithFallback(Long userId) {
        Map<String, User> resultMap = new HashMap<>();
        
        for (Map.Entry<String, DataSourceMetaInfo> entry : DataSourceRegistry.getAllDataSources().entrySet()) {
            String cityKey = entry.getKey();
            
            try {
                DataSourceUtil.switchByCity(cityKey);
                Optional<User> user = userRepository.findById(userId);
                if (user.isPresent()) {
                    resultMap.put(cityKey, user.get());
                }
            } catch (Exception e) {
                System.err.println("Failed to query from " + cityKey + ": " + e.getMessage());
            } finally {
                DataSourceUtil.clearDataSource();
            }
        }
        
        return resultMap;
    }
    
    public long getUserCountFromCity(String city) {
        if (city == null || city.isEmpty()) {
            throw new DataSourceException("City cannot be null or empty", "");
        }
        
        if (!DataSourceRegistry.contains(city)) {
            throw new DataSourceException("Invalid city: " + city, city);
        }
        
        DataSourceUtil.switchByCity(city);
        try {
            return userRepository.count();
        } catch (Exception e) {
            throw new DataSourceException(
                "Failed to count users from datasource: " + city,
                city,
                e
            );
        } finally {
            DataSourceUtil.clearDataSource();
        }
    }
    
    public Map<String, Long> getUserCountFromAllCities() {
        Map<String, Long> countMap = new HashMap<>();
        
        for (String cityKey : DataSourceRegistry.getAllDataSources().keySet()) {
            try {
                long count = getUserCountFromCity(cityKey);
                countMap.put(cityKey, count);
            } catch (Exception e) {
                System.err.println("Failed to count users from " + cityKey + ": " + e.getMessage());
                countMap.put(cityKey, 0L);
            }
        }
        
        return countMap;
    }
    
    public void validateDataSourceConnection(String city) throws DataSourceException {
        if (!DataSourceRegistry.contains(city)) {
            throw new DataSourceException("Invalid city: " + city, city);
        }
        
        DataSourceUtil.switchByCity(city);
        try {
            userRepository.count();
        } catch (Exception e) {
            throw new DataSourceException(
                "Failed to connect to datasource: " + city,
                city,
                e
            );
        } finally {
            DataSourceUtil.clearDataSource();
        }
    }
    
    public Map<String, Boolean> validateAllDataSourceConnections() {
        Map<String, Boolean> validationResults = new HashMap<>();
        
        for (String cityKey : DataSourceRegistry.getAllDataSources().keySet()) {
            try {
                validateDataSourceConnection(cityKey);
                validationResults.put(cityKey, true);
            } catch (Exception e) {
                System.err.println("Validation failed for " + cityKey + ": " + e.getMessage());
                validationResults.put(cityKey, false);
            }
        }
        
        return validationResults;
    }
    
}
