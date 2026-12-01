@echo off
chcp 65001 >nul
REM 一键编译并启动所有服务（Windows），每个服务一个独立窗口，关闭窗口即停止服务
cd /d %~dp0

echo ^>^>^> 编译打包...
call gradlew.bat clean bootJar -q || exit /b 1

start "eureka-server :8761" java -jar eureka-server\build\libs\eureka-server-1.0.0.jar
echo ^>^>^> 等待 Eureka 启动 (15s)...
timeout /t 15 /nobreak >nul
start "user-service :8081" java -jar user-service\build\libs\user-service-1.0.0.jar --server.port=8081
start "user-service :8082" java -jar user-service\build\libs\user-service-1.0.0.jar --server.port=8082
start "order-service :8090" java -jar order-service\build\libs\order-service-1.0.0.jar
start "gateway :9000" java -jar gateway\build\libs\gateway-1.0.0.jar

echo.
echo 全部已启动。约 30 秒后服务完成注册，然后访问：
echo   Eureka 控制台:  http://localhost:8761
echo   经网关查询订单: http://localhost:9000/api/orders/1
echo   负载均衡演示:   http://localhost:9000/api/orders/lb-test
echo   Zipkin 链路:    http://localhost:9411
