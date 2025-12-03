package com.example.interceptor;

import com.example.datasource.util.DataSourceUtil;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class LoginInterceptor implements HandlerInterceptor {
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String userCity = request.getHeader("X-User-City");
        
        if (userCity != null && !userCity.isEmpty()) {
            DataSourceUtil.switchByCity(userCity);
        }
        
        return true;
    }
    
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        DataSourceUtil.clearDataSource();
    }
    
}
