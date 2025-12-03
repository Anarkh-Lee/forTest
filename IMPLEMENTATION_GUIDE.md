# 实现指南

本文档详细说明了动态数据源切换的实现原理和各个组件的作用。

## 项目架构

```
┌─────────────────────────────────────────────────────────────┐
│                     Spring Boot Application                  │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│  ┌──────────────┐      ┌──────────────┐                      │
│  │  Controller  │◄─────┤   Service    │                      │
│  └──────────────┘      └──────────────┘                      │
│         ▲                     ▲                              │
│         │                     │                              │
│    HTTP Request          Business Logic                      │
│         │                     │                              │
│  ┌──────┴─────────────────────┴────────────────┐            │
│  │                                              │            │
│  │  ┌────────────────────────────────────┐    │            │
│  │  │   DataSourceAspect (AOP)            │    │            │
│  │  │  - Intercept @DataSource Methods   │    │            │
│  │  │  - Manage ThreadLocal Context      │    │            │
│  │  └────────────────────────────────────┘    │            │
│  │                                              │            │
│  │  ┌────────────────────────────────────┐    │            │
│  │  │   LoginInterceptor                  │    │            │
│  │  │  - Extract city from header        │    │            │
│  │  │  - Switch datasource automatically │    │            │
│  │  └────────────────────────────────────┘    │            │
│  │                                              │            │
│  └──────────────────────────────────────────────┘            │
│         ▼                                                     │
│  ┌──────────────────────────────────────────────┐            │
│  │      DynamicDataSource                       │            │
│  │  (AbstractRoutingDataSource)                 │            │
│  │  - Route to correct datasource based on     │            │
│  │    ThreadLocal context                       │            │
│  └──────────────────────────────────────────────┘            │
│         ▼                                                     │
│  ┌────────┬────────┬────────┬────────┬────────┐             │
│  │        │        │        │        │        │             │
│  ▼        ▼        ▼        ▼        ▼        ▼             │
│ Master Beijing Shanghai Guangzhou Shenzhen ...             │
│  DB      DB       DB        DB       DB                    │
│         (Multiple MySQL Databases)                          │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

## 核心组件详解

### 1. DataSourceContextHolder - ThreadLocal 管理器

```java
public class DataSourceContextHolder {
    private static final ThreadLocal<String> CONTEXT_HOLDER = new ThreadLocal<>();
    
    // 设置当前线程的数据源
    public static void setDataSource(String dataSourceKey) {
        CONTEXT_HOLDER.set(dataSourceKey);
    }
    
    // 获取当前线程的数据源（默认返回 "master"）
    public static String getDataSource() {
        String dataSourceKey = CONTEXT_HOLDER.get();
        return dataSourceKey == null ? "master" : dataSourceKey;
    }
    
    // 清理当前线程的数据源
    public static void clearDataSource() {
        CONTEXT_HOLDER.remove();
    }
}
```

**职责**: 
- 使用 ThreadLocal 存储每个线程的数据源标识
- 线程隔离，互不干扰
- 每个请求都有独立的数据源上下文

**为什么使用 ThreadLocal**:
- Spring 使用线程池处理请求，每个请求在独立线程中执行
- ThreadLocal 确保每个线程有独立的数据源上下文
- 线程完成后需要清理，防止内存泄漏

### 2. DynamicDataSource - 动态路由数据源

```java
public class DynamicDataSource extends AbstractRoutingDataSource {
    public DynamicDataSource(Map<Object, Object> targetDataSources, 
                            DataSource defaultDataSource) {
        setTargetDataSources(targetDataSources);
        setDefaultTargetDataSource(defaultDataSource);
        afterPropertiesSet();
    }
    
    @Override
    protected Object determineCurrentLookupKey() {
        return DataSourceContextHolder.getDataSource();
    }
}
```

**职责**:
- 继承 Spring 的 AbstractRoutingDataSource
- 在 determineCurrentLookupKey() 中动态决定使用哪个数据源
- 根据 ThreadLocal 中的值查找对应的物理数据源

**工作流程**:
1. 请求来临
2. AOP/拦截器设置 ThreadLocal
3. Hibernate/MyBatis 获取数据源连接时调用 determineCurrentLookupKey()
4. 返回 ThreadLocal 中的数据源键值
5. AbstractRoutingDataSource 查找对应的数据源
6. 使用相应的数据源执行 SQL

### 3. DataSourceConfig - 数据源配置

```java
@Configuration
public class DataSourceConfig {
    
    @Bean
    public DataSource masterDataSource() { }
    
    @Bean
    public DataSource beijingDataSource() { }
    
    // ... 其他数据源
    
    @Bean
    @Primary
    public DataSource dynamicDataSource(...) {
        Map<Object, Object> targetDataSources = new HashMap<>();
        targetDataSources.put("master", masterDataSource);
        targetDataSources.put("beijing", beijingDataSource);
        // ... 注册其他数据源
        
        return new DynamicDataSource(targetDataSources, masterDataSource);
    }
}
```

**职责**:
- 配置多个 Druid 数据源
- 注册所有数据源到 DynamicDataSource
- 设置默认数据源为 master

**配置顺序**:
1. 为每个城市创建独立的 DataSource Bean
2. 创建 Map 存储所有数据源
3. 创建 DynamicDataSource 并传入 Map
4. 将 DynamicDataSource 设置为 @Primary，供 Spring 使用

### 4. DataSourceAspect - AOP 切面

```java
@Aspect
@Component
public class DataSourceAspect {
    
    @Before("@annotation(com.example.datasource.annotation.DataSource)")
    public void beforeSwitchDataSource(JoinPoint joinPoint) {
        // 1. 反射获取方法上的 @DataSource 注解
        // 2. 提取数据源名称
        // 3. 设置到 ThreadLocal
        DataSourceContextHolder.setDataSource(dataSourceKey);
    }
    
    @After("@annotation(com.example.datasource.annotation.DataSource)")
    public void afterSwitchDataSource(JoinPoint joinPoint) {
        // 清理 ThreadLocal
        DataSourceContextHolder.clearDataSource();
    }
}
```

**工作原理**:
1. Spring AOP 扫描所有被 @DataSource 注解的方法
2. 方法执行前拦截（@Before）
3. 从注解中提取数据源名称
4. 设置到 ThreadLocal
5. 执行业务方法（使用设定的数据源）
6. 方法执行后清理（@After）

**示例**:
```java
@DataSource("beijing")
public User getUserFromBeijing(Long id) {
    // 方法执行时，DynamicDataSource 会使用 beijing 数据源
    return userRepository.findById(id).orElse(null);
}
```

### 5. LoginInterceptor - 请求拦截器

```java
@Component
public class LoginInterceptor implements HandlerInterceptor {
    
    @Override
    public boolean preHandle(HttpServletRequest request, ...) {
        String userCity = request.getHeader("X-User-City");
        
        if (userCity != null && !userCity.isEmpty()) {
            DataSourceUtil.switchByCity(userCity);
        }
        return true;
    }
    
    @Override
    public void afterCompletion(HttpServletRequest request, ...) {
        DataSourceUtil.clearDataSource();
    }
}
```

**工作流程**:
1. 请求进入 preHandle() 方法
2. 从请求头 X-User-City 中提取城市信息
3. 调用 DataSourceUtil.switchByCity() 设置 ThreadLocal
4. 请求处理完成后调用 afterCompletion()
5. 清理 ThreadLocal

**注册方式**:
```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/**");
    }
}
```

### 6. DataSourceUtil - 工具类

```java
public class DataSourceUtil {
    
    public static void switchByCity(String city) {
        // 根据城市名称切换数据源
        DataSourceContextHolder.setDataSource(city.toLowerCase());
    }
    
    public static String getCurrentDataSource() {
        return DataSourceContextHolder.getDataSource();
    }
    
    public static void clearDataSource() {
        DataSourceContextHolder.clearDataSource();
    }
}
```

**提供便利的操作方法**:
- switchByCity(): 根据城市名切换
- switchToXXX(): 特定城市的快捷方法
- getCurrentDataSource(): 查询当前数据源
- clearDataSource(): 清理数据源

## 请求处理流程

### 场景 1: 使用拦截器的请求

```
Client Request
    │
    ├─ Header: X-User-City: beijing
    │
    ▼
LoginInterceptor.preHandle()
    │
    ├─ 读取 X-User-City: beijing
    │
    ├─ DataSourceUtil.switchByCity("beijing")
    │   └─ DataSourceContextHolder.setDataSource("beijing")
    │       └─ ThreadLocal.set("beijing")
    │
    ▼
DispatcherServlet 路由请求
    │
    ▼
Controller 方法
    │
    ├─ 调用 Service
    │
    ▼
Service 方法
    │
    ├─ 调用 Repository (JPA/Hibernate)
    │
    ▼
Hibernate 获取数据源连接
    │
    ├─ DynamicDataSource.determineCurrentLookupKey()
    │   └─ DataSourceContextHolder.getDataSource()
    │       └─ ThreadLocal.get() = "beijing"
    │
    ├─ 查找对应的数据源: beijingDataSource
    │
    ▼
执行 SQL (使用 beijing_db)
    │
    ▼
返回结果
    │
    ▼
LoginInterceptor.afterCompletion()
    │
    ├─ DataSourceUtil.clearDataSource()
    │   └─ DataSourceContextHolder.clearDataSource()
    │       └─ ThreadLocal.remove()
    │
    ▼
返回响应给 Client
```

### 场景 2: 使用 @DataSource 注解的请求

```
Request
    │
    ▼
Controller 方法
    │
    ├─ 调用 @DataSource("shanghai") 标注的 Service 方法
    │
    ▼
DataSourceAspect.beforeSwitchDataSource()
    │
    ├─ 读取方法上的 @DataSource 注解
    │
    ├─ 提取 dataSourceKey: "shanghai"
    │
    ├─ DataSourceContextHolder.setDataSource("shanghai")
    │   └─ ThreadLocal.set("shanghai")
    │
    ▼
执行 Service 方法
    │
    ├─ Hibernate 获取数据源时
    │   └─ DynamicDataSource 使用 "shanghai" 数据源
    │
    ▼
SQL 执行 (使用 shanghai_db)
    │
    ▼
方法返回结果
    │
    ▼
DataSourceAspect.afterSwitchDataSource()
    │
    ├─ DataSourceContextHolder.clearDataSource()
    │   └─ ThreadLocal.remove()
    │
    ▼
返回响应
```

## 数据源切换的关键点

### 1. 线程隔离

```
线程 1: Request A (城市: beijing)
  │
  ├─ ThreadLocal.set("beijing")
  │
  └─ 使用 beijing 数据源查询
  
线程 2: Request B (城市: shanghai)
  │
  ├─ ThreadLocal.set("shanghai")
  │
  └─ 使用 shanghai 数据源查询

# 两个线程独立，互不干扰
```

### 2. 内存泄漏防护

```java
// 错误做法：没有清理 ThreadLocal
public void queryUsers() {
    DataSourceUtil.switchToBeijing();
    List<User> users = userRepository.findAll();
    // 没有调用 clearDataSource()
    // ThreadLocal 中的数据仍然保留，线程复用时会导致泄漏
}

// 正确做法 1：使用 try-finally
public void queryUsers() {
    DataSourceUtil.switchToBeijing();
    try {
        List<User> users = userRepository.findAll();
    } finally {
        DataSourceUtil.clearDataSource();
    }
}

// 正确做法 2：使用 @DataSource 注解（自动清理）
@DataSource("beijing")
public List<User> queryUsers() {
    return userRepository.findAll();
}

// 正确做法 3：使用拦截器（自动清理）
// 请求头中传递 X-User-City
```

### 3. 默认数据源

```java
// 当没有指定数据源时，默认使用 master
public String getDataSource() {
    String dataSourceKey = CONTEXT_HOLDER.get();
    return dataSourceKey == null ? "master" : dataSourceKey;
}

// 在 DataSourceConfig 中设置
public DataSource dynamicDataSource(...) {
    // ...
    setDefaultTargetDataSource(masterDataSource);
}
```

## 性能考虑

### 1. 连接池配置

```yaml
spring:
  datasource:
    druid:
      master:
        initial-size: 5          # 初始化连接数
        min-idle: 5              # 最小空闲连接数
        max-active: 20           # 最大活跃连接数
        max-wait: 60000          # 最大等待时间（ms）
```

调整建议:
- 初始化连接数：根据应用启动时的并发需求
- 最小空闲连接：保留最小连接数以快速响应
- 最大活跃连接：根据数据库的连接限制和应用的并发数
- 最大等待时间：业务容忍的等待时间

### 2. 连接复用

```
请求 1 → 获取连接 → 执行 SQL → 归还连接
                          ↓
请求 2 → 复用连接 → 执行 SQL → 归还连接
```

Druid 的连接池会复用已关闭的连接，提高性能。

### 3. 避免频繁切换

```java
// 不好的做法：频繁切换数据源
for (String city : cities) {
    DataSourceUtil.switchByCity(city);
    // 只查询一条数据
    User user = userRepository.findById(userId);
}

// 好的做法：批量查询
Map<String, User> users = new HashMap<>();
for (String city : cities) {
    DataSourceUtil.switchByCity(city);
    List<User> userList = userRepository.findAll();
    // 一次查询多条数据
    users.putAll(userList.stream().collect(...));
}
```

## 异常处理

### 1. 数据源不存在

```java
public void switchByCity(String city) {
    if (!DataSourceRegistry.contains(city)) {
        throw new DataSourceException("Invalid city: " + city);
    }
    DataSourceContextHolder.setDataSource(city);
}
```

### 2. 数据库连接失败

```java
try {
    DataSourceUtil.switchByCity("beijing");
    List<User> users = userRepository.findAll();
} catch (DataAccessException e) {
    // 数据库连接失败
    logger.error("Failed to query from beijing datasource", e);
} finally {
    DataSourceUtil.clearDataSource();
}
```

### 3. 手动清理失败

```java
try {
    DataSourceUtil.switchToBeijing();
    // ... 业务操作
} catch (Exception e) {
    logger.error("Error occurred", e);
} finally {
    try {
        DataSourceUtil.clearDataSource();
    } catch (Exception cleanupException) {
        logger.error("Failed to clean datasource", cleanupException);
    }
}
```

## 总结

| 组件 | 职责 | 使用场景 |
|------|------|--------|
| DataSourceContextHolder | ThreadLocal 管理 | 核心，所有方式都依赖 |
| DynamicDataSource | 动态路由 | 核心，SQL 执行时使用 |
| DataSourceConfig | 初始化配置 | 应用启动时 |
| DataSourceAspect | AOP 切面 | 使用 @DataSource 注解 |
| LoginInterceptor | 拦截器 | 使用请求头切换 |
| DataSourceUtil | 工具类 | 手动切换数据源 |

选择合适的组合方式，可以灵活实现各种数据源切换需求。

