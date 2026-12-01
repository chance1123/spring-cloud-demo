# Spring Cloud 微服务示例（Gradle 多模块）

一个可以在本地直接跑起来的 Spring Cloud 入门工程，覆盖：

| 能力 | 组件 | 所在模块 |
|---|---|---|
| 服务注册与发现 | Spring Cloud Netflix **Eureka** | eureka-server + 所有服务 |
| 远程调用 | **OpenFeign**、`@LoadBalanced RestTemplate` | order-service |
| 负载均衡 | **Spring Cloud LoadBalancer**（轮询 / 随机可切换） | order-service、gateway |
| 熔断与降级 | **Resilience4j**（Spring Cloud CircuitBreaker） | order-service、gateway |
| 服务网关 | **Spring Cloud Gateway** | gateway |
| 链路追踪 | **Micrometer Tracing + Brave + Zipkin** | 所有业务服务 |

## 版本

- JDK **17+**（17 / 21 均可）
- Gradle 8.14.3（已内置 wrapper，无需本地安装）
- Spring Boot 3.3.5 + Spring Cloud 2023.0.3

## 架构

```
                    ┌──────────────────┐
  客户端 ──────────▶ │ gateway :9000    │  路由 / 全局过滤器 / 网关熔断
                    └───────┬──────────┘
                            │ lb://order-service
                    ┌───────▼──────────┐
                    │ order-service    │  Feign / RestTemplate
                    │ :8090            │  LoadBalancer + Resilience4j
                    └───────┬──────────┘
                            │ lb://user-service（轮询）
                ┌───────────┴───────────┐
        ┌───────▼───────┐       ┌───────▼───────┐
        │ user-service  │       │ user-service  │
        │ :8081         │       │ :8082         │
        └───────────────┘       └───────────────┘

  所有服务注册到 eureka-server :8761，调用链上报到 Zipkin :9411
```

## 快速开始

### 1. 启动 Zipkin（链路追踪，可选但推荐）

三选一：

```bash
# Docker
docker run -d --name zipkin -p 9411:9411 openzipkin/zipkin

# 或者直接下载 jar 运行（需要 JDK 17+）
curl -sSL https://zipkin.io/quickstart.sh | bash -s
java -jar zipkin.jar

# 桌面版docker
如果有桌面版的docker 可以直接在里面搜索openzipkin/zipkin,然后下载下来 运行Run
在运行之前配置好container名称、端口映射(只需要配置9411那一栏，不用管9410那一栏)，然后启动，访问http://localhost:9411就行
```

不启动 Zipkin 服务也能正常运行，只是日志里会有上报失败的警告。

### 2. 启动所有服务

**macOS / Linux：**

```bash
chmod +x gradlew start-all.sh stop-all.sh
./start-all.sh        # 停止：./stop-all.sh
```

**Windows：** 双击 `start-all.bat`（每个服务开一个窗口，关窗口即停止）。

**在 IDEA 里跑：** 用 IDEA 打开项目根目录（作为 Gradle 项目导入），依次运行：
`EurekaServerApplication` → `UserServiceApplication`（两次，第二次在 Run Configuration 的
Program arguments 里加 `--server.port=8082`，并勾选 *Allow multiple instances*）→
`OrderServiceApplication` → `GatewayApplication`。

**手动命令行：**

```bash
./gradlew bootJar
java -jar eureka-server/build/libs/eureka-server-1.0.0.jar
java -jar user-service/build/libs/user-service-1.0.0.jar --server.port=8081
java -jar user-service/build/libs/user-service-1.0.0.jar --server.port=8082
java -jar order-service/build/libs/order-service-1.0.0.jar
java -jar gateway/build/libs/gateway-1.0.0.jar
```

如果是使用idea工具，也可以单独运行每个模块的启动类，效果一样，个人更建议这种

启动后等 **20~30 秒** 让服务注册和拉取注册表，打开 http://localhost:8761 应能看到
`USER-SERVICE(2)`、`ORDER-SERVICE`、`GATEWAY`。

## 功能演示

### ① 服务注册

打开 http://localhost:8761 查看实例列表。关掉一个 user-service，约 15 秒后它会从列表中消失。

### ② 远程调用

```bash
# Feign 声明式调用
curl http://localhost:8090/orders/1
# RestTemplate + @LoadBalanced + 编程式熔断
curl http://localhost:8090/orders/1/rest
```

返回的订单里嵌了从 user-service 拿到的用户信息。

### ③ 负载均衡

```bash
curl 'http://localhost:8090/orders/lb-test?times=10'
# {"user-service:8081":5,"user-service:8082":5}
```

默认轮询round-robin。把 `order-service/src/main/resources/application.yml` 中的
`demo.loadbalancer.strategy` 改为 `random`，重启 order-service 即切换为随机策略。

默认轮询策略，如果是两个服务实例，则请求会交替落在两个实例上，请求次数会比较平均
随机策略，如果是两个服务实例，则请求会随机落在两个实例上，请求次数会不太平均

### ④ 熔断与降级

```bash
# 超时降级：下游睡 5s，Feign read-timeout 3s => 返回降级数据
curl http://localhost:8090/orders/slow/1

# 异常降级 + 熔断：连续调用 6 次以上
for i in $(seq 1 8); do curl -s http://localhost:8090/orders/fail/1; echo; done

# 查看熔断器状态，UserClientgetUserFailLong 应为 OPEN
curl http://localhost:8090/orders/circuit-breakers
```

熔断打开后，请求不再发往 user-service（user-service 日志里不再出现“模拟异常”），直接返回降级结果；
10 秒后进入 HALF_OPEN 试探。熔断参数见 `order-service/.../config/OrderCircuitBreakerConfig.java`。

> 每个 Feign 方法有独立的熔断器，所以 `/orders/fail/1` 熔断不影响 `/orders/1`。

### ⑤ 服务网关

```bash
# 显式路由：/api/** 转发并重写路径
curl -i http://localhost:9000/api/orders/1     # 响应头带 X-Gateway
curl http://localhost:9000/api/users/2

# 基于服务名的自动路由
curl http://localhost:9000/order-service/orders/1

# 全局过滤器：模拟鉴权拦截，返回 403
curl -i -H "X-Block: true" http://localhost:9000/api/orders/1

# 查看所有路由
curl http://localhost:9000/actuator/gateway/routes

# 网关层降级：停掉 order-service 后再访问
curl http://localhost:9000/api/orders/1
# {"code":503,"message":"订单服务暂时不可用，请稍后再试（网关降级）",...}
```

### ⑥ 链路追踪

1. 访问几次 `curl http://localhost:9000/api/orders/1`
2. 每个服务的日志里都能看到同一个 traceId，例如：
   ```
   INFO [order-service,6745a1c2e3f4b5a6...,1a2b3c4d...] ... 查询订单 orderId=1（Feign）
   ```
3. 打开 http://localhost:9411 → *Run Query*，点开一条 trace，可以看到
   `gateway → order-service → user-service` 的完整调用链和每段耗时。
   试试 `/api/orders/slow/1`，能直观看到超时那一段。

## 项目结构

```
spring-cloud-demo
├── build.gradle / settings.gradle     # 统一的版本和依赖管理
├── eureka-server                      # 注册中心
├── user-service                       # 服务提供者
│   └── controller/UserController      # 正常 / 慢 / 异常 三种接口
├── order-service                      # 服务消费者
│   ├── client/UserClient              # Feign 客户端
│   ├── client/UserClientFallbackFactory  # Feign 降级
│   ├── config/LoadBalancerConfig      # 负载均衡策略
│   ├── config/OrderCircuitBreakerConfig # 熔断参数
│   ├── config/RestTemplateConfig      # @LoadBalanced RestTemplate
│   └── service/OrderService           # 两种调用方式 + 编程式熔断
└── gateway                            # 服务网关
    ├── application.yml                # 路由规则
    ├── filter/AccessLogGlobalFilter   # 全局过滤器
    ├── controller/FallbackController  # 网关降级
    └── config/GatewayCircuitBreakerConfig
```

## 常见问题

- **依赖下载慢**：打开根目录 `build.gradle`、`settings.gradle` 中被注释的阿里云镜像；
  Gradle 本身下载慢可改 `gradle/wrapper/gradle-wrapper.properties` 里的腾讯云地址。
- **调用报 `No servers available for service: user-service`**：服务刚启动还没完成注册，等 20~30 秒再试。
- **端口被占用**：在启动参数里加 `--server.port=xxxx` 修改。
- **为什么没有 Hystrix / Ribbon / Zuul / Sleuth？** 它们已停止维护，在 Spring Cloud 2020+ 中分别由
  Resilience4j、LoadBalancer、Gateway、Micrometer Tracing 取代，本工程使用的都是当前推荐的组件。
