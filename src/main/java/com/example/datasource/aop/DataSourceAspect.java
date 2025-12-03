package com.example.datasource.aop;

import com.example.datasource.annotation.DataSource;
import com.example.datasource.context.DataSourceContextHolder;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

@Aspect
@Component
public class DataSourceAspect {
    
    @Before("@annotation(com.example.datasource.annotation.DataSource)")
    public void beforeSwitchDataSource(JoinPoint joinPoint) {
        Class<?> targetClass = joinPoint.getTarget().getClass();
        String methodName = joinPoint.getSignature().getName();
        Class<?>[] parameterTypes = ((org.aspectj.lang.reflect.MethodSignature) joinPoint.getSignature()).getParameterTypes();
        
        try {
            Method method = targetClass.getMethod(methodName, parameterTypes);
            DataSource dataSourceAnnotation = method.getAnnotation(DataSource.class);
            
            if (dataSourceAnnotation != null) {
                String dataSourceKey = dataSourceAnnotation.value();
                if (dataSourceKey != null && !dataSourceKey.isEmpty()) {
                    DataSourceContextHolder.setDataSource(dataSourceKey);
                }
            }
        } catch (NoSuchMethodException e) {
            e.printStackTrace();
        }
    }
    
    @After("@annotation(com.example.datasource.annotation.DataSource)")
    public void afterSwitchDataSource(JoinPoint joinPoint) {
        DataSourceContextHolder.clearDataSource();
    }
    
}
