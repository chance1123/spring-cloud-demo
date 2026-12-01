#!/usr/bin/env bash
# 一键编译并在后台启动所有服务（macOS / Linux / Git Bash）
set -e
cd "$(dirname "$0")"
mkdir -p logs

echo ">>> 编译打包..."
./gradlew clean bootJar -q

start() {  # $1=名称 $2=jar $3=额外参数
  echo ">>> 启动 $1"
  nohup java -jar "$2" $3 > "logs/$1.log" 2>&1 &
  echo $! >> logs/pids
}

rm -f logs/pids
start eureka-server  eureka-server/build/libs/eureka-server-1.0.0.jar
echo ">>> 等待 Eureka 启动 (15s)..."; sleep 15
start user-service-8081 user-service/build/libs/user-service-1.0.0.jar "--server.port=8081"
start user-service-8082 user-service/build/libs/user-service-1.0.0.jar "--server.port=8082"
start order-service  order-service/build/libs/order-service-1.0.0.jar
start gateway        gateway/build/libs/gateway-1.0.0.jar

echo
echo "全部已启动，日志在 logs/ 目录。约 30 秒后服务完成注册，然后可以访问："
echo "  Eureka 控制台:   http://localhost:8761"
echo "  经网关查询订单:  curl http://localhost:9000/api/orders/1"
echo "  负载均衡演示:    curl http://localhost:9000/api/orders/lb-test"
echo "  Zipkin 链路:     http://localhost:9411 (需先启动 Zipkin，见 README)"
echo "停止全部服务:      ./stop-all.sh"
