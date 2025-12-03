# 项目结构详解

## 文件树

```
dynamic-datasource-demo/
├── .gitignore                          # Git 忽略文件配置
├── pom.xml                             # Maven 项目配置文件
├── README.md                           # 项目说明文档
├── USAGE_EXAMPLES.md                   # 使用示例文档
├── IMPLEMENTATION_GUIDE.md             # 实现指南文档
├── PROJECT_STRUCTURE.md                # 本文件
│
└── src/
    ├── main/
    │   ├── java/com/example/
    │   │   ├── Application.java        # Spring Boot 主应用类
    │   │   │
    │   │   ├── config/
    │   │   │   └── WebConfig.java      # Web 配置类（注册拦截器）
    │   │   │
    │   │   ├── controller/
    │   │   │   ├── UserController.java     # 用户控制器
    │   │   │   └── DataSourceController.java # 数据源控制器
    │   │   │
    │   │   ├── service/
    │   │   │   ├── UserService.java        # 用户业务服务
    │   │   │   └── AdvancedDataSourceService.java # 高级数据源服务
    │   │   │
    │   │   ├── repository/
    │   │   │   └── UserRepository.java # 用户数据访问层（JPA）
    │   │   │
    │   │   ├── entity/
    │   │   │   └── User.java           # 用户实体类
    │   │   │
    │   │   ├── interceptor/
    │   │   │   └── LoginInterceptor.java   # 登录请求拦截器
    │   │   │
    │   │   └── datasource/
    │   │       ├── annotation/
    │   │       │   └── DataSource.java     # @DataSource 注解定义
    │   │       │
    │   │       ├── context/
    │   │       │   └── DataSourceContextHolder.java  # ThreadLocal 管理器
    │   │       │
    │   │       ├── config/
    │   │       │   ├── DynamicDataSource.java    # 动态数据源实现
    │   │       │   ├── DataSourceConfig.java     # 数据源初始化配置
    │   │       │   ├── DataSourceMetaInfo.java   # 数据源元数据
    │   │       │   └── DataSourceRegistry.java   # 数据源注册表
    │   │       │
    │   │       ├── aop/
    │   │       │   └── DataSourceAspect.java     # AOP 切面
    │   │       │
    │   │       ├── util/
    │   │       │   └── DataSourceUtil.java       # 数据源工具类
    │   │       │
    │   │       └── exception/
    │   │           └── DataSourceException.java  # 自定义异常类
    │   │
    │   └── resources/
    │       └── application.yml          # Spring Boot 配置文件
    │
    └── test/
        └── java/                        # 单元测试目录（待扩展）

```

## 核心组件详细说明

### 数据源配置层 (datasource/)

#### annotation/
- **DataSource.java**
  - 自定义注解，用于标注需要切换数据源的方法
  - 支持类级别和方法级别

#### context/
- **DataSourceContextHolder.java**
  - 使用 ThreadLocal 存储当前数据源标识
  - 提供 setDataSource/getDataSource/clearDataSource 方法
  - 核心的上下文管理器

#### config/
- **DynamicDataSource.java**
  - 继承 AbstractRoutingDataSource
  - 动态选择目标数据源
  - 在每次获取连接时根据 ThreadLocal 值决定使用的数据源

- **DataSourceConfig.java**
  - Spring 配置类
  - 创建 5 个 Druid 数据源（master, beijing, shanghai, guangzhou, shenzhen）
  - 创建 DynamicDataSource Bean
  - 注册所有数据源到动态路由器

- **DataSourceMetaInfo.java**
  - 数据源元信息类
  - 存储数据源的 key、城市、描述等信息

- **DataSourceRegistry.java**
  - 数据源注册表
  - 维护所有可用数据源的元数据
  - 提供查询和注册接口

#### aop/
- **DataSourceAspect.java**
  - AOP 切面
  - 拦截被 @DataSource 注解标注的方法
  - 在方法执行前设置数据源，执行后清理

#### util/
- **DataSourceUtil.java**
  - 工具类提供便捷方法
  - switchByCity()/switchToXXX() 方法
  - getCurrentDataSource()/clearDataSource() 方法

#### exception/
- **DataSourceException.java**
  - 自定义异常类
  - 用于数据源相关的异常情况

### 业务层

#### entity/
- **User.java**
  - JPA 实体类
  - 映射到各数据库中的 users 表
  - 包含 id, username, password, email, city 字段

#### repository/
- **UserRepository.java**
  - Spring Data JPA 仓库接口
  - 提供基础的 CRUD 操作
  - 自动使用 DynamicDataSource 进行数据库操作

#### service/
- **UserService.java**
  - 用户业务服务
  - 包含登录逻辑和数据源切换
  - 提供各城市的查询方法（使用 @DataSource 注解）

- **AdvancedDataSourceService.java**
  - 高级数据源服务
  - 提供数据源验证、多城市查询、计数统计等高级功能
  - 包含错误处理和降级策略

### 控制层

#### controller/
- **UserController.java**
  - REST API 控制器
  - 提供用户登录、查询、创建等接口
  - 演示各种数据源切换方式

- **DataSourceController.java**
  - 数据源管理 API
  - 提供数据源列表、验证、状态查询等接口

### 配置层

#### config/
- **WebConfig.java**
  - Spring MVC 配置类
  - 注册 LoginInterceptor 拦截器

#### interceptor/
- **LoginInterceptor.java**
  - HTTP 请求拦截器
  - 从请求头获取城市信息并自动切换数据源
  - 请求完成后自动清理

### 应用层

- **Application.java**
  - Spring Boot 主应用类
  - @SpringBootApplication 注解开启所有自动配置

### 配置文件

- **application.yml**
  - Spring Boot 配置文件
  - 定义 5 个 Druid 数据源的连接信息
  - 配置 JPA、日志等其他组件

## 数据源配置说明

### 支持的数据源

| 数据源 | 配置 Key | 对应数据库 |
|------|---------|---------|
| Master | master | master_db |
| 北京 | beijing | beijing_db |
| 上海 | shanghai | shanghai_db |
| 广州 | guangzhou | guangzhou_db |
| 深圳 | shenzhen | shenzhen_db |

### 如何扩展

#### 1. 添加新城市数据源

在 `application.yml` 中添加：
```yaml
spring:
  datasource:
    druid:
      chengdu:
        driver-class-name: com.mysql.cj.jdbc.Driver
        url: jdbc:mysql://localhost:3306/chengdu_db
        username: root
        password: root
        # ... 其他配置
```

在 `DataSourceConfig.java` 中添加：
```java
@Bean
@ConfigurationProperties("spring.datasource.druid.chengdu")
public DataSource chengduDataSource() {
    return DruidDataSourceBuilder.create().build();
}
```

在 `dynamicDataSource()` 方法中注册：
```java
targetDataSources.put("chengdu", chengduDataSource);
```

在 `DataSourceRegistry.java` 中添加：
```java
static {
    REGISTRY.put("chengdu", new DataSourceMetaInfo("chengdu", "Chengdu", "..."));
}
```

在 `DataSourceUtil.java` 中添加快捷方法：
```java
public static void switchToChengdu() {
    DataSourceContextHolder.setDataSource("chengdu");
}
```

#### 2. 修改数据源连接信息

直接修改 `application.yml` 中对应数据源的配置。

#### 3. 调整连接池参数

在 `application.yml` 中修改各数据源的连接池参数：
```yaml
initial-size: 5
min-idle: 5
max-active: 20
max-wait: 60000
```

## 依赖关系图

```
Application
    ↓
DataSourceConfig (初始化)
    ├─ DynamicDataSource
    │  └─ DataSourceContextHolder (使用 ThreadLocal)
    │
    └─ Druid DataSources
       └─ MySQL Databases

WebConfig (注册)
    ├─ LoginInterceptor
    │  └─ DataSourceUtil
    │     └─ DataSourceContextHolder
    │
    └─ DispatcherServlet

DataSourceAspect (AOP)
    └─ @DataSource annotation
       ├─ DataSourceContextHolder
       └─ DataSourceUtil

UserService
    ├─ @DataSource annotation
    ├─ DataSourceUtil
    └─ UserRepository (JPA)
       └─ DynamicDataSource
          └─ 多个 Druid DataSources

AdvancedDataSourceService
    ├─ DataSourceRegistry
    ├─ DataSourceUtil
    └─ UserRepository
       └─ DynamicDataSource
```

## API 端点总结

### 用户管理 (/api/users)
- `GET /api/users` - 获取所有用户
- `GET /api/users/{id}` - 根据 ID 获取用户
- `POST /api/users/login` - 用户登录
- `GET /api/users/beijing/{id}` - 从北京数据库获取用户
- `GET /api/users/shanghai/{id}` - 从上海数据库获取用户
- `GET /api/users/guangzhou/{id}` - 从广州数据库获取用户
- `GET /api/users/shenzhen/{id}` - 从深圳数据库获取用户
- `POST /api/users` - 创建新用户
- `DELETE /api/users/{id}` - 删除用户

### 数据源管理 (/api/datasources)
- `GET /api/datasources/list` - 列出所有数据源
- `GET /api/datasources/info/{city}` - 获取指定数据源信息
- `GET /api/datasources/user/{city}/{userId}` - 从指定城市获取用户
- `GET /api/datasources/user/{userId}/all-cities` - 从所有城市获取用户
- `GET /api/datasources/count/{city}` - 获取指定城市的用户数
- `GET /api/datasources/count/all-cities` - 获取所有城市的用户数
- `GET /api/datasources/validate/{city}` - 验证指定城市的数据库连接
- `GET /api/datasources/validate/all-cities` - 验证所有数据库连接

## 测试建议

### 单元测试

1. **DataSourceContextHolder 单元测试**
   - 测试 set/get/clear 操作
   - 测试默认值

2. **DataSourceUtil 单元测试**
   - 测试各种切换方法
   - 测试清理功能

3. **Service 单元测试**
   - 使用 Mock 数据源
   - 测试数据源切换逻辑

### 集成测试

1. **多数据源查询测试**
   - 创建多个测试数据库
   - 验证数据正确路由到各库

2. **拦截器测试**
   - 测试请求头识别
   - 测试数据源自动切换

3. **AOP 切面测试**
   - 测试注解识别
   - 测试自动清理

4. **并发测试**
   - 验证 ThreadLocal 的线程隔离

## 性能优化建议

1. **连接池优化**
   - 根据并发需求调整 initial-size 和 max-active
   - 定期监控连接池状态

2. **查询优化**
   - 避免频繁切换数据源
   - 使用批量操作减少切换次数

3. **缓存优化**
   - 缓存用户与城市的映射
   - 缓存数据源元数据

4. **异步处理**
   - 对于非实时的跨城市查询使用异步处理
   - 使用消息队列进行数据同步

## 安全建议

1. **权限控制**
   - 限制用户只能访问其所属城市的数据
   - 在服务层添加权限检查

2. **输入验证**
   - 验证城市参数的合法性
   - 防止 SQL 注入

3. **日志记录**
   - 记录数据源切换操作
   - 记录异常情况用于审计

4. **异常处理**
   - 避免在异常信息中暴露系统细节
   - 定义统一的错误响应格式

