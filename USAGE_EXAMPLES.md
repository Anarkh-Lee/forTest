# 使用示例

本文档提供了 3 种主要的数据源切换使用方式的详细示例。

## 示例 1: 使用 @DataSource 注解（推荐）

### 优点
- 代码简洁
- 自动清理 ThreadLocal
- 适合明确指定特定数据源的场景

### 实现示例

```java
@Service
public class UserService {
    
    @Autowired
    private UserRepository userRepository;
    
    // 查询北京数据库中的用户
    @DataSource("beijing")
    public User getUserFromBeijing(Long id) {
        return userRepository.findById(id).orElse(null);
    }
    
    // 查询上海数据库中的用户
    @DataSource("shanghai")
    public User getUserFromShanghai(Long id) {
        return userRepository.findById(id).orElse(null);
    }
    
    // 查询广州数据库中的用户
    @DataSource("guangzhou")
    public User getUserFromGuangzhou(Long id) {
        return userRepository.findById(id).orElse(null);
    }
}
```

### 控制器调用

```java
@RestController
@RequestMapping("/api/users")
public class UserController {
    
    @Autowired
    private UserService userService;
    
    @GetMapping("/beijing/{id}")
    public ResponseEntity<User> getUserFromBeijing(@PathVariable Long id) {
        // 自动切换到 beijing 数据源
        User user = userService.getUserFromBeijing(id);
        if (user != null) {
            return ResponseEntity.ok(user);
        }
        return ResponseEntity.notFound().build();
    }
}
```

### 使用方式

```bash
# 获取北京数据库中 id 为 1 的用户
curl -X GET http://localhost:8080/api/users/beijing/1

# 获取上海数据库中 id 为 2 的用户
curl -X GET http://localhost:8080/api/users/shanghai/2
```

---

## 示例 2: 使用 DataSourceUtil 工具类

### 优点
- 灵活，可动态决定切换哪个数据源
- 适合根据运行时条件切换数据源的场景

### 实现示例

```java
@Service
public class UserService {
    
    @Autowired
    private UserRepository userRepository;
    
    // 登录时根据用户城市信息切换数据源
    public User login(String username, String password) {
        // 先使用 master 数据源查询用户
        User user = userRepository.findByUsername(username);
        
        if (user != null && user.getPassword().equals(password)) {
            // 根据用户的城市信息切换到对应数据源
            if (user.getCity() != null) {
                DataSourceUtil.switchByCity(user.getCity());
            }
            return user;
        }
        
        return null;
    }
    
    // 根据条件获取用户信息
    public User getUserByCityAndId(String city, Long id) {
        // 动态切换数据源
        DataSourceUtil.switchByCity(city);
        try {
            return userRepository.findById(id).orElse(null);
        } finally {
            // 手动清理 ThreadLocal（可选，拦截器也会自动清理）
            DataSourceUtil.clearDataSource();
        }
    }
    
    // 批量获取多个城市的用户
    public Map<String, User> getUsersFromMultipleCities(Long id) {
        Map<String, User> resultMap = new HashMap<>();
        String[] cities = {"beijing", "shanghai", "guangzhou", "shenzhen"};
        
        for (String city : cities) {
            DataSourceUtil.switchByCity(city);
            User user = userRepository.findById(id).orElse(null);
            if (user != null) {
                resultMap.put(city, user);
            }
        }
        
        // 最后清理 ThreadLocal
        DataSourceUtil.clearDataSource();
        
        return resultMap;
    }
}
```

### 控制器调用

```java
@RestController
@RequestMapping("/api/users")
public class UserController {
    
    @Autowired
    private UserService userService;
    
    @PostMapping("/login")
    public ResponseEntity<User> login(@RequestBody LoginRequest loginRequest) {
        User user = userService.login(loginRequest.getUsername(), loginRequest.getPassword());
        if (user != null) {
            return ResponseEntity.ok(user);
        }
        return ResponseEntity.status(401).build();
    }
    
    @GetMapping("/city/{city}/user/{id}")
    public ResponseEntity<User> getUserByCityAndId(
            @PathVariable String city,
            @PathVariable Long id) {
        User user = userService.getUserByCityAndId(city, id);
        if (user != null) {
            return ResponseEntity.ok(user);
        }
        return ResponseEntity.notFound().build();
    }
    
    @GetMapping("/multi-city/{id}")
    public ResponseEntity<Map<String, User>> getUsersFromMultipleCities(@PathVariable Long id) {
        Map<String, User> users = userService.getUsersFromMultipleCities(id);
        return ResponseEntity.ok(users);
    }
}
```

### 使用方式

```bash
# 用户登录，系统会根据用户城市自动切换数据源
curl -X POST http://localhost:8080/api/users/login \
  -H "Content-Type: application/json" \
  -d '{"username": "user1", "password": "password123"}'

# 指定城市和用户 ID 获取用户
curl -X GET http://localhost:8080/api/users/city/beijing/user/1

# 从多个城市的数据库中获取用户
curl -X GET http://localhost:8080/api/users/multi-city/1
```

---

## 示例 3: 使用 LoginInterceptor 拦截器

### 优点
- 自动在每个请求时根据请求头切换数据源
- 适合前端统一管理用户城市信息的场景
- 自动清理 ThreadLocal

### 实现示例

拦截器已在 `LoginInterceptor` 中实现：

```java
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
```

### 控制器实现

```java
@RestController
@RequestMapping("/api/users")
public class UserController {
    
    @Autowired
    private UserService userService;
    
    // 这个方法会使用拦截器自动切换的数据源
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        // 如果请求头中有 X-User-City，会自动切换到对应数据源
        List<User> users = userService.getAllUsers();
        return ResponseEntity.ok(users);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        Optional<User> user = userService.getUserById(id);
        return user.map(ResponseEntity::ok)
                   .orElseGet(() -> ResponseEntity.notFound().build());
    }
    
    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody User user) {
        User savedUser = userService.saveUser(user);
        return ResponseEntity.ok(savedUser);
    }
}
```

### 使用方式

```bash
# 获取北京数据库中的所有用户
curl -X GET http://localhost:8080/api/users \
  -H "X-User-City: beijing"

# 获取上海数据库中 id 为 1 的用户
curl -X GET http://localhost:8080/api/users/1 \
  -H "X-User-City: shanghai"

# 在广州数据库中创建新用户
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -H "X-User-City: guangzhou" \
  -d '{
    "username": "user_gz",
    "password": "password",
    "email": "user_gz@example.com",
    "city": "guangzhou"
  }'

# 如果没有指定 X-User-City，会使用默认的 master 数据源
curl -X GET http://localhost:8080/api/users
```

---

## 数据源切换流程图

### 注解方式（@DataSource）

```
Request → Controller
           ↓
         Service Method (@DataSource("beijing"))
           ↓
         Before AOP
           ├─ Read Annotation
           └─ DataSourceContextHolder.setDataSource("beijing")
           ↓
         Execute Service Method (use beijing datasource)
           ↓
         After AOP
           └─ DataSourceContextHolder.clearDataSource()
           ↓
         Response
```

### 工具类方式（DataSourceUtil）

```
Request → Controller
           ↓
         Service Method
           ├─ DataSourceUtil.switchByCity("beijing")
           ├─ Execute Business Logic (use beijing datasource)
           └─ DataSourceUtil.clearDataSource()
           ↓
         Response
```

### 拦截器方式（LoginInterceptor）

```
Request (Header: X-User-City: beijing)
           ↓
         LoginInterceptor.preHandle
           └─ DataSourceUtil.switchByCity("beijing")
           ↓
         Request Processing
           ├─ All database operations use beijing datasource
           └─ Thread processing
           ↓
         LoginInterceptor.afterCompletion
           └─ DataSourceUtil.clearDataSource()
           ↓
         Response
```

---

## 常见场景

### 场景 1: 基于用户城市的数据隔离

```java
@Service
public class OrderService {
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private UserService userService;
    
    public Order getOrderForUser(Long userId) {
        // 先从 master 数据库获取用户信息
        User user = userService.getUserById(userId).orElse(null);
        
        if (user != null && user.getCity() != null) {
            // 然后切换到用户所在城市的数据库获取订单
            DataSourceUtil.switchByCity(user.getCity());
            
            try {
                return orderRepository.findByUserId(userId);
            } finally {
                DataSourceUtil.clearDataSource();
            }
        }
        
        return null;
    }
}
```

### 场景 2: 数据同步到多个城市数据库

```java
@Service
public class DataSyncService {
    
    @Autowired
    private UserRepository userRepository;
    
    public void syncUserToAllCities(User user) {
        String[] cities = {"beijing", "shanghai", "guangzhou", "shenzhen"};
        
        for (String city : cities) {
            DataSourceUtil.switchByCity(city);
            try {
                // 更新用户信息到各城市数据库
                userRepository.save(user);
            } finally {
                DataSourceUtil.clearDataSource();
            }
        }
    }
}
```

### 场景 3: 跨城市数据查询

```java
@Service
public class ReportService {
    
    @Autowired
    private UserRepository userRepository;
    
    public Map<String, Long> getUserCountByCity() {
        Map<String, Long> cityCountMap = new HashMap<>();
        String[] cities = {"beijing", "shanghai", "guangzhou", "shenzhen"};
        
        for (String city : cities) {
            DataSourceUtil.switchByCity(city);
            try {
                long count = userRepository.count();
                cityCountMap.put(city, count);
            } finally {
                DataSourceUtil.clearDataSource();
            }
        }
        
        return cityCountMap;
    }
}
```

---

## 最佳实践

1. **优先使用 @DataSource 注解**: 代码更清晰，自动处理清理。

2. **在 finally 块中清理**: 使用 try-finally 确保 ThreadLocal 被清理。

3. **避免 ThreadLocal 泄漏**: 始终确保调用 `clearDataSource()`。

4. **拦截器与注解结合**: 根据场景选择合适的组合方案。

5. **单一职责**: 每个数据源操作明确指定目标数据库。

6. **错误处理**: 在异常发生时也要清理 ThreadLocal。

---

## 故障排查

### 问题 1: 数据源切换不生效

**解决方案**:
- 检查是否正确注入了 DataSourceUtil
- 确认数据源名称拼写正确
- 验证数据库连接配置是否正确

### 问题 2: ThreadLocal 泄漏

**解决方案**:
- 确保在 finally 块中调用 clearDataSource()
- 使用拦截器时确保已在 WebConfig 中注册
- 检查 AOP 是否正确配置

### 问题 3: 连接池耗尽

**解决方案**:
- 调整 application.yml 中的 max-active 值
- 确保及时关闭连接
- 监控 Druid 的连接池状态

