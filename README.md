# ShortUrlGenerator
用于将长网址转换为唯一的短链接，并通过访问该短链接实现重定向
## ·本地环境搭建与启动步骤：

### 数据库采用MySQL：

```CREATE DATABASE shortlink_service;

USE shortlink_service;

CREATE TABLE short_links (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    short_code VARCHAR(8) NOT NULL UNIQUE,
    long_url TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```
### Redis:

·请启动本地 Redis 服务，默认端口 6379

### *spring boot配置：*

```spring.datasource.url=jdbc:mysql://localhost:3306/shortlink_service?useSSL=false&serverTimezone=UTC

spring.datasource.username=root
spring.datasource.password=123456
spring.jpa.hibernate.ddl-auto=none

spring.data.redis.host=127.0.0.1
spring.data.redis.port=6379
```

### 启动项目:

```
mvn spring-boot:run
```

### 测试接口:
```
创建短链接：POST http://localhost:8080/v1/links

访问短链接：GET http://localhost:8080/{short_code}
```

## 短 Code 生成算法:

长度：6~8 位

字符集：[a-zA-Z0-9]

使用 SecureRandom 生成随机短码

## 冲突处理：

数据库 short_code 字段设置 UNIQUE

如果保存时抛出冲突异常，重新生成新短码

每尝试几次可增加短码长度，降低重复概率

最大重试次数：MAX_RETRIES = 10

## 速率限制架构设计

接口：POST /v1/links

规则：同一 IP 1 分钟最多请求 10 次

实现：

Redis INCR + EXPIRE 计数

超过限制返回 429 Too Many Requests

## 数据库表结构及索引：

```
CREATE TABLE short_links (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    short_code VARCHAR(8) NOT NULL UNIQUE,  -- 唯一索引
    long_url TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

id：自增主键

short_code：短链接码，唯一索引

long_url：原始长链接

created_at：创建时间

## 项目结构:
src/main/java/com/example/getshorturl/

├ controller/

│  ├── ShortLinkController.java  # POST 创建短链接

│  └── RedirectController.java   # GET 短链接重定向

├ entity/

│  └── ShortLink.java

├ repository/

│  └── ShortLinkRepository.java

├ config/

  │  └── RedisConfig.java

├ service/

│  └── ShortLinkService.java

├ dao/

│  └── UrlRequest.java

└ GetShortUrlApplication.java
