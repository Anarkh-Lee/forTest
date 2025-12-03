# Dynamic DataSource Switching Demo

Spring Boot + MySQL + Druid 动态数据源切换实现

## 项目概述

这个项目演示了如何在 Spring Boot 应用中使用 Druid 连接池和 ThreadLocal 实现动态数据源切换。用户登录后，系统会根据用户信息自动切换到对应城市的数据库。

## 技术栈

- **框架**: Spring Boot 2.7.14
- **数据库**: MySQL
- **连接池**: Druid 1.2.18
- **数据源管理**: ThreadLocal
- **ORM**: Spring Data JPA
- **构建工具**: Maven

## 项目结构

```
src/main/java/com/example/
├── Application.java                          # 主应用类
├── config/
│   └── WebConfig.java                        # Web 配置
├── controller/
│   └── UserController.java                   # 用户控制器
├── datasource/
│   ├── annotation/
│   │   └── DataSource.java                   # 数据源注解
│   ├── aop/
│   │   └── DataSourceAspect.java             # AOP 切面
│   ├── config/
│   │   ├── DataSourceConfig.java             # 数据源配置
│   │   └── DynamicDataSource.java            # 动态数据源
│   ├── context/
│   │   └── DataSourceContextHolder.java      # ThreadLocal 管理
│   └── util/
│       └── DataSourceUtil.java               # 工具类
├── entity/
│   └── User.java                             # 用户实体
├── interceptor/
│   └── LoginInterceptor.java                 # 登录拦截器
├── repository/
│   └── UserRepository.java                   # 用户仓库
└── service/
    └── UserService.java                      # 用户服务
```

## 核心组件说明

### 1. DataSourceContextHolder (ThreadLocal 管理器)

```java
public class DataSourceContextHolder {
    private static final ThreadLocal<String> CONTEXT_HOLDER = new ThreadLocal<>();
    
    public static void setDataSource(String dataSourceKey) { }
    public static String getDataSource() { }
    public static void clearDataSource() { }
}
```

**职责**: 使用 ThreadLocal 存储当前线程的数据源标识

### 2. DynamicDataSource (动态数据源)

继承自 `AbstractRoutingDataSource`，根据 ThreadLocal 中存储的键值动态切换数据源。

```java
@Override
protected Object determineCurrentLookupKey() {
    return DataSourceContextHolder.getDataSource();
}
```

### 3. DataSourceConfig (数据源配置)

配置多个数据源（master, beijing, shanghai, guangzhou, shenzhen），并将它们注册到 DynamicDataSource 中。

### 4. DataSourceAspect (AOP 切面)

拦截被 `@DataSource` 注解标注的方法，自动切换数据源。

```java
@Before("@annotation(com.example.datasource.annotation.DataSource)")
public void beforeSwitchDataSource(JoinPoint joinPoint) { }

@After("@annotation(com.example.datasource.annotation.DataSource)")
public void afterSwitchDataSource(JoinPoint joinPoint) { }
```

### 5. LoginInterceptor (登录拦截器)

在请求前根据请求头中的城市信息切换数据源。

### 6. DataSourceUtil (工具类)

提供便利的数据源切换方法：

```java
DataSourceUtil.switchToBeijing();
DataSourceUtil.switchByCity("shanghai");
DataSourceUtil.getCurrentDataSource();
DataSourceUtil.clearDataSource();
```

## 使用方式

### 方式 1: 使用注解 (@DataSource)

```java
@Service
public class UserService {
    
    @DataSource("beijing")
    public User getUserFromBeijing(Long id) {
        return userRepository.findById(id).orElse(null);
    }
}
```

当调用 `getUserFromBeijing()` 方法时，AOP 会自动切换到 beijing 数据源，方法执行完后自动清理。

### 方式 2: 使用工具类 (DataSourceUtil)

```java
// 在服务中直接切换数据源
public User login(String username, String password) {
    User user = userRepository.findByUsername(username);
    if (user != null && user.getPassword().equals(password)) {
        if (user.getCity() != null) {
            DataSourceUtil.switchByCity(user.getCity());
        }
        return user;
    }
    return null;
}
```

### 方式 3: 使用拦截器 (LoginInterceptor)

客户端请求时在请求头中传递城市信息：

```bash
curl -H "X-User-City: beijing" http://localhost:8080/api/users
```

拦截器会自动根据请求头切换数据源。

## 数据库配置

修改 `application.yml` 中的数据库连接信息：

```yaml
spring:
  datasource:
    druid:
      master:
        url: jdbc:mysql://localhost:3306/master_db
        username: root
        password: root
      beijing:
        url: jdbc:mysql://localhost:3306/beijing_db
        username: root
        password: root
      # ... 其他数据源配置
```

## API 示例

### 1. 用户登录

```bash
POST /api/users/login
Content-Type: application/json

{
  "username": "user1",
  "password": "password123"
}
```

登录时会自动根据用户所属城市切换到对应数据源。

### 2. 获取用户信息（使用注解）

```bash
GET /api/users/beijing/1
```

该接口会自动切换到 beijing 数据源查询用户信息。

### 3. 获取所有用户（使用拦截器）

```bash
GET /api/users
X-User-City: shanghai
```

拦截器会识别请求头中的城市信息，自动切换到 shanghai 数据源。

### 4. 创建用户

```bash
POST /api/users
Content-Type: application/json
X-User-City: guangzhou

{
  "username": "user2",
  "password": "password456",
  "email": "user2@example.com",
  "city": "guangzhou"
}
```

## 异常处理与清理

1. **AOP 切面自动清理**: 使用 @DataSource 注解的方法，在执行完毕后会自动调用 `DataSourceContextHolder.clearDataSource()` 清理 ThreadLocal。

2. **拦截器自动清理**: LoginInterceptor 在 `afterCompletion` 中调用 `DataSourceUtil.clearDataSource()` 清理数据源。

3. **手动清理**: 如需手动清理，可调用 `DataSourceUtil.clearDataSource()`。

## 运行步骤

1. **准备数据库**

   创建以下数据库：
   - master_db
   - beijing_db
   - shanghai_db
   - guangzhou_db
   - shenzhen_db

   在每个数据库中执行以下 SQL：

   ```sql
   CREATE TABLE users (
       id BIGINT AUTO_INCREMENT PRIMARY KEY,
       username VARCHAR(100) NOT NULL UNIQUE,
       password VARCHAR(100) NOT NULL,
       email VARCHAR(100),
       city VARCHAR(50)
   );
   ```

2. **修改配置**

   修改 `application.yml` 中的数据库连接信息（URL、用户名、密码）。

3. **启动应用**

   ```bash
   mvn clean install
   mvn spring-boot:run
   ```

4. **测试接口**

   使用 Postman 或 curl 测试上述 API 示例。

## 注意事项

1. **数据源隔离**: 不同城市的数据库是完全隔离的，请确保每个数据库都有独立的连接池。

2. **性能优化**: 根据应用的并发量，在 `application.yml` 中调整连接池的 `initial-size` 和 `max-active` 参数。

3. **线程安全**: ThreadLocal 在线程结束时需要清理，防止内存泄漏。项目已在拦截器和 AOP 中处理了自动清理。

4. **默认数据源**: 如果没有指定数据源，会默认使用 `master` 数据源。

## 扩展建议

1. **支持动态数据源注册**: 可扩展为支持在运行时添加新的数据源。

2. **数据源连接监控**: 集成 Druid 的监控功能，实时查看连接池状态。

3. **数据源路由策略**: 可实现更复杂的路由策略，如基于用户角色、地区等的智能路由。

4. **缓存用户信息**: 缓存用户与城市的映射关系，减少数据库查询。

5. **多租户支持**: 扩展为完整的多租户解决方案。

## 许可证

MIT License
