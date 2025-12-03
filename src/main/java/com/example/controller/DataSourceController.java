package com.example.controller;

import com.example.datasource.config.DataSourceMetaInfo;
import com.example.datasource.config.DataSourceRegistry;
import com.example.datasource.exception.DataSourceException;
import com.example.entity.User;
import com.example.service.AdvancedDataSourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/datasources")
public class DataSourceController {
    
    @Autowired
    private AdvancedDataSourceService advancedDataSourceService;
    
    @GetMapping("/list")
    public ResponseEntity<Map<String, DataSourceMetaInfo>> listDataSources() {
        return ResponseEntity.ok(DataSourceRegistry.getAllDataSources());
    }
    
    @GetMapping("/info/{city}")
    public ResponseEntity<DataSourceMetaInfo> getDataSourceInfo(@PathVariable String city) {
        DataSourceMetaInfo metaInfo = DataSourceRegistry.getDataSourceMetaInfo(city);
        if (metaInfo != null) {
            return ResponseEntity.ok(metaInfo);
        }
        return ResponseEntity.notFound().build();
    }
    
    @GetMapping("/user/{city}/{userId}")
    public ResponseEntity<?> getUserFromCity(@PathVariable String city, @PathVariable Long userId) {
        try {
            User user = advancedDataSourceService.getUserFromCityWithValidation(city, userId);
            if (user != null) {
                return ResponseEntity.ok(user);
            }
            return ResponseEntity.notFound().build();
        } catch (DataSourceException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }
    
    @GetMapping("/user/{userId}/all-cities")
    public ResponseEntity<Map<String, User>> getUserFromAllCities(@PathVariable Long userId) {
        Map<String, User> users = advancedDataSourceService.getUserFromMultipleCitiesWithFallback(userId);
        return ResponseEntity.ok(users);
    }
    
    @GetMapping("/count/{city}")
    public ResponseEntity<?> getUserCountFromCity(@PathVariable String city) {
        try {
            long count = advancedDataSourceService.getUserCountFromCity(city);
            Map<String, Long> result = new java.util.HashMap<>();
            result.put("city", count);
            return ResponseEntity.ok(result);
        } catch (DataSourceException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }
    
    @GetMapping("/count/all-cities")
    public ResponseEntity<Map<String, Long>> getUserCountFromAllCities() {
        Map<String, Long> countMap = advancedDataSourceService.getUserCountFromAllCities();
        return ResponseEntity.ok(countMap);
    }
    
    @GetMapping("/validate/{city}")
    public ResponseEntity<?> validateDataSourceConnection(@PathVariable String city) {
        try {
            advancedDataSourceService.validateDataSourceConnection(city);
            Map<String, String> result = new java.util.HashMap<>();
            result.put("status", "success");
            result.put("message", "DataSource " + city + " is connected successfully");
            return ResponseEntity.ok(result);
        } catch (DataSourceException e) {
            Map<String, String> errorResult = new java.util.HashMap<>();
            errorResult.put("status", "failed");
            errorResult.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResult);
        }
    }
    
    @GetMapping("/validate/all-cities")
    public ResponseEntity<Map<String, Boolean>> validateAllDataSourceConnections() {
        Map<String, Boolean> validationResults = advancedDataSourceService.validateAllDataSourceConnections();
        return ResponseEntity.ok(validationResults);
    }
    
}
