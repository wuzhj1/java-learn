# MySQL 由浅入深学习指南（基于 MySQL 8.4 LTS）

> 参考来源：MySQL 8.4 Reference Manual（<https://dev.mysql.com/doc/refman/8.4/en/>）
> 定位：从“会写 SQL”到“懂原理、能优化、会排障”的渐进式学习路线。
> 风格约定：每章先给**结论要点**，再给**可运行示例**，最后给**自检清单**；SQL 示例默认基于 `utf8mb4` 字符集与 InnoDB 存储引擎。

## 目录

| 阶段 | 章节 | 你会学到 |
|---|---|---|
| 入门 | [第 0 章 版本与学习路线](#第-0-章-版本与学习路线) | 8.4 LTS 关键变化、学习地图 |
| 入门 | [第 1 章 MySQL 快速上手](#第-1-章-mysql-快速上手) | 安装、连接、架构、库表操作 |
| 基础 | [第 2 章 SQL 基础](#第-2-章-sql-基础) | DDL/DML/DQL、数据类型、约束、函数 |
| 进阶 | [第 3 章 进阶 SQL](#第-3-章-进阶-sql) | JOIN、子查询、CTE、窗口函数、视图、存储过程 |
| 核心 | [第 4 章 索引原理与设计](#第-4-章-索引原理与设计) | B+Tree、聚簇索引、覆盖索引、最左前缀、索引失效 |
| 核心 | [第 5 章 EXPLAIN 与查询优化](#第-5-章-explain-与查询优化) | 执行计划、Extra、慢查询、改写技巧 |
| 核心 | [第 6 章 事务、锁与 MVCC](#第-6-章-事务锁与-mvcc) | ACID、隔离级别、Read View、锁类型、死锁 |
| 底层 | [第 7 章 InnoDB 底层原理](#第-7-章-innodb-底层原理) | Buffer Pool、redo/undo/binlog、两阶段提交 |
| 运维 | [第 8 章 高可用、备份与运维](#第-8-章-高可用备份与运维) | 备份恢复、主从复制、分区、权限、参数调优 |
| 实战 | [第 9 章 实战练习与面试高频问答](#第-9-章-实战练习与面试高频问答) | 建库建表演练、20 道高频问答 |
| 附录 | [第 10 章 官方文档索引](#第-10-章-官方文档索引) | 按主题列出官方链接 |

---

## 第 0 章 版本与学习路线

### 0.1 为什么以 8.4 为准

- MySQL 8.4 是 **LTS（长期支持）** 版本，8.4 官方手册对应 8.0 之后的首个长期支持系列；社区版与企业版共用同一套 SQL 语法与 InnoDB 引擎。
- 默认认证插件自 8.0 起已是 `caching_sha2_password`；**8.4.0 起旧的 `mysql_native_password` 插件默认不再启用**，只有启动时加 `--mysql-native-password=ON` 或在 `[mysqld]` 中配置 `mysql_native_password=ON` 才可使用。`default_authentication_plugin` 系统变量在 8.4 被移除，改用 `authentication_policy`。
- 8.4 移除了一批旧语法：`CHANGE MASTER TO` → `CHANGE REPLICATION SOURCE TO`、`START SLAVE` → `START REPLICA`、`STOP SLAVE` → `STOP REPLICA`、`SHOW SLAVE STATUS` → `SHOW REPLICA STATUS`、`SHOW SLAVE HOSTS` → `SHOW REPLICAS`、`RESET SLAVE` → `RESET REPLICA`、`SHOW MASTER STATUS` → `SHOW BINARY LOG STATUS`、`RESET MASTER` → `RESET BINARY LOGS AND GTIDS`；`expire_logs_days` 被移除，改用 `binlog_expire_logs_seconds`（默认 30 天）。
- 8.4 调整了若干 InnoDB 默认参数，例如 `innodb_redo_log_capacity`（以容量而非文件数配置 redo log）、`innodb_buffer_pool_instances`（按 buffer pool 大小自动推导）、`innodb_io_capacity` 默认 10000、`innodb_log_buffer_size` 默认 64 MiB 等。升级或调参时不要照搬 5.7/8.0 的经验值。
- 8.4 的 InnoDB 默认行格式为 `DYNAMIC`，默认字符集为 `utf8mb4`，默认排序规则 `utf8mb4_0900_ai_ci`。

### 0.2 学习路线（建议 4 周）

```text
第 1 周  入门 + SQL 基础      第 1~2 章   能独立建库建表、写 CRUD 与聚合查询
第 2 周  进阶 SQL             第 3 章     掌握 JOIN/子查询/CTE/窗口函数/视图
第 3 周  索引 + EXPLAIN       第 4~5 章   能看懂执行计划并定位慢 SQL
第 4 周  事务 + InnoDB + 运维 第 6~8 章   理解 MVCC/锁/日志/复制，能处理死锁与备份
```

### 0.3 如何阅读本指南

- **只写 SQL 的开发者**：第 1~5 章必读，第 6 章至少掌握隔离级别与锁的现象。
- **后端/架构方向**：全部章节，重点第 4、5、6、7 章。
- **DBA/运维方向**：第 5~8 章 + 第 10 章官方手册对应章节。
- 每章末尾的“自检清单”用于判断是否掌握，建议配合 `mysql` 客户端亲手敲一遍示例。

### 0.4 术语速查

| 术语 | 含义 |
|---|---|
| DDL | 数据定义语言：`CREATE/ALTER/DROP/TRUNCATE` |
| DML | 数据操作语言：`INSERT/UPDATE/DELETE`（广义含 `SELECT`） |
| DQL | 数据查询语言：`SELECT` |
| DCL | 数据控制语言：`GRANT/REVOKE` |
| TCL | 事务控制语言：`BEGIN/COMMIT/ROLLBACK/SAVEPOINT` |
| MVCC | 多版本并发控制，InnoDB 用 undo 版本链 + Read View 实现 |
| WAL | Write-Ahead Logging，先写 redo log 再刷脏页 |
| 回表 | 二级索引查到主键后，再回聚簇索引取完整行 |
| 覆盖索引 | 查询所需列全部在二级索引中，无需回表 |

---

## 第 1 章 MySQL 快速上手

### 1.1 核心要点

- MySQL 是 **C/S 架构**的关系型数据库：服务端 `mysqld`，客户端 `mysql` 命令行、Workbench、驱动（JDBC/Connector 等）。
- 逻辑架构自上而下：**连接层**（连接池、认证）→ **Server 层**（解析器、优化器、执行器、缓存/权限）→ **存储引擎层**（InnoDB 为默认且 8.4 中不可禁用）。
- 一条查询的大致路径：连接 → 解析（词法/语法）→ 优化器生成执行计划 → 执行器调用 InnoDB 接口 → 返回结果。
- 一个 MySQL 实例可以包含多个数据库（schema），一个数据库包含表、视图、存储过程等对象。
- 8.4 中 InnoDB 始终启用；MyISAM 等旧引擎仍存在但不再推荐用于新业务。

### 1.2 安装与启动（Windows 示例）

1. 从 <https://dev.mysql.com/downloads/mysql/> 下载 MySQL 8.4 Community Server 的 ZIP 或 MSI。
2. ZIP 方式：解压后初始化数据目录并安装服务（在管理员 PowerShell 中执行）：

```powershell
# 假设解压到 C:\mysql-8.4
cd C:\mysql-8.4\bin
.\mysqld --initialize-insecure --console --basedir=C:\mysql-8.4 --datadir=C:\mysql-8.4\data
.\mysqld --install MySQL84 --defaults-file=C:\mysql-8.4\my.ini
net start MySQL84
```

3. MSI 方式：按向导设置 root 密码与端口（默认 3306），安装为 Windows 服务。
4. 建议的 `my.ini` 最小配置：

```ini
[mysqld]
basedir=C:/mysql-8.4
datadir=C:/mysql-8.4/data
port=3306
character-set-server=utf8mb4
collation-server=utf8mb4_0900_ai_ci
default-storage-engine=InnoDB
```

> 提示：Windows 路径在 `my.ini` 中建议使用正斜杠 `/`；修改配置后需重启服务生效。

### 1.3 连接与常用客户端命令

```powershell
mysql -h 127.0.0.1 -P 3306 -u root -p
```

进入 `mysql>` 后：

```sql
-- 查看版本、当前用户、当前数据库
SELECT VERSION(), CURRENT_USER(), DATABASE();

-- 查看所有数据库 / 引擎 / 字符集
SHOW DATABASES;
SHOW ENGINES;
SHOW CHARACTER SET LIKE 'utf8mb4';

-- 查看系统变量
SHOW VARIABLES LIKE 'innodb_buffer_pool_size';
SHOW VARIABLES LIKE 'transaction_isolation';
SELECT @@autocommit, @@sql_mode;
```

常用 `mysql` 客户端内命令（不需要分号）：

| 命令 | 作用 |
|---|---|
| `\h` 或 `HELP` | 帮助 |
| `\s` 或 `STATUS` | 连接状态与服务器信息 |
| `\u db` 或 `USE db` | 切换数据库 |
| `\G` | 以竖排方式显示结果（`SELECT ... \G`） |
| `\c` | 取消当前输入 |
| `source path.sql` | 执行 SQL 脚本文件 |
| `exit` / `quit` | 退出 |

### 1.4 第一个数据库与表

```sql
CREATE DATABASE IF NOT EXISTS learn_mysql
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE learn_mysql;

CREATE TABLE IF NOT EXISTS student (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(50)     NOT NULL               COMMENT '姓名',
  age         TINYINT UNSIGNED                       COMMENT '年龄',
  email       VARCHAR(100)                           COMMENT '邮箱',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_email (email)
) ENGINE=InnoDB COMMENT='学生表';

INSERT INTO student (name, age, email) VALUES
  ('张三', 18, 'zhangsan@example.com'),
  ('李四', 20, 'lisi@example.com'),
  ('王五', 22, NULL);

SELECT * FROM student;
```

查看表结构：

```sql
DESC student;              -- 或 DESCRIBE student;
SHOW CREATE TABLE student; -- 查看完整建表语句（含引擎、字符集、索引）
SHOW INDEX FROM student;   -- 查看索引
```

### 1.5 自检清单

- [ ] 能说出 MySQL 连接层、Server 层、存储引擎层各自负责什么
- [ ] 能独立启动 MySQL 服务并用 `mysql` 客户端连接
- [ ] 能创建数据库、表并查看 `SHOW CREATE TABLE` 结果
- [ ] 知道 `utf8mb4` 与 InnoDB 是 8.4 的默认选择

---

## 第 2 章 SQL 基础

### 2.1 DDL：库、表、列与索引

```sql
-- 创建库
CREATE DATABASE IF NOT EXISTS shop DEFAULT CHARACTER SET utf8mb4;

-- 创建表：主键、唯一、非空、默认值、自增、注释、索引
CREATE TABLE shop.product (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  sku         VARCHAR(32)     NOT NULL,
  name        VARCHAR(128)    NOT NULL,
  price       DECIMAL(10,2)   NOT NULL DEFAULT 0.00,
  stock       INT             NOT NULL DEFAULT 0,
  status      TINYINT         NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sku (sku),
  KEY idx_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- 修改表结构（DDL）
ALTER TABLE shop.product ADD COLUMN category_id INT NULL AFTER name;
ALTER TABLE shop.product MODIFY COLUMN name VARCHAR(200) NOT NULL;
ALTER TABLE shop.product CHANGE COLUMN stock quantity INT NOT NULL DEFAULT 0;
ALTER TABLE shop.product ADD INDEX idx_category (category_id);
ALTER TABLE shop.product DROP INDEX idx_category;
ALTER TABLE shop.product RENAME COLUMN quantity TO stock;

-- 删除
DROP TABLE IF EXISTS shop.product;
TRUNCATE TABLE shop.product; -- 清空数据、重置自增，DDL，不可回滚
```

> **注意**：`TRUNCATE` 是 DDL，会隐式提交且不能回滚；`DELETE FROM t` 是 DML，可回滚但逐行删除较慢且不重置自增。

### 2.2 数据类型与选型

| 类别 | 常用类型 | 说明与选型建议 |
|---|---|---|
| 整数 | `TINYINT` / `SMALLINT` / `MEDIUMINT` / `INT` / `BIGINT` | 按取值范围选最小够用的；金额不要用浮点，用 `DECIMAL` 或整数分 |
| 定点/浮点 | `DECIMAL(M,D)` / `FLOAT` / `DOUBLE` | 金额、计费场景用 `DECIMAL`；科学计算用浮点 |
| 字符串 | `CHAR(N)` / `VARCHAR(N)` / `TEXT` / `BLOB` | 定长短串用 `CHAR`；变长常用 `VARCHAR`；大文本用 `TEXT`（不适合建普通索引） |
| 日期时间 | `DATE` / `TIME` / `DATETIME` / `TIMESTAMP` / `YEAR` | `DATETIME` 不受时区影响、范围 1000~9999 年；`TIMESTAMP` 受 `time_zone` 影响且范围到 2038-01-19，业务上更推荐 `DATETIME` |
| 布尔 | `BOOLEAN` / `BOOL` | 实际是 `TINYINT(1)` 的同义词，用 0/1 表示 |
| 枚举 | `ENUM` / `SET` | 谨慎使用，变更枚举值需 DDL |
| 二进制 | `BINARY` / `VARBINARY` / `BLOB` | 存储哈希、密文等 |
| JSON | `JSON` | 8.0+ 支持 `JSON_EXTRACT`、`->`、`->>`、多值索引、函数索引 |

**选型口诀**：够用最小、能非空不 NULL、金额用 `DECIMAL`、字符串用 `utf8mb4`、时间用 `DATETIME`、大字段拆表。

### 2.3 约束

| 约束 | 作用 | 示例 |
|---|---|---|
| `PRIMARY KEY` | 主键，唯一且非空，InnoDB 聚簇索引 | `PRIMARY KEY (id)` |
| `AUTO_INCREMENT` | 自增列，通常配主键 | `id BIGINT AUTO_INCREMENT` |
| `UNIQUE` | 唯一约束，可 NULL（多个 NULL 不冲突） | `UNIQUE KEY uk_email (email)` |
| `NOT NULL` | 非空 | `name VARCHAR(50) NOT NULL` |
| `DEFAULT` | 默认值 | `status TINYINT NOT NULL DEFAULT 1` |
| `CHECK` | 8.0.16 起真正生效的检查约束 | `CHECK (price >= 0)` |
| `FOREIGN KEY` | 外键，保证引用完整性（高并发互联网业务常改为应用层保证） | `FOREIGN KEY (user_id) REFERENCES user(id)` |

```sql
CREATE TABLE shop.orders (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id     BIGINT UNSIGNED NOT NULL,
  amount      DECIMAL(12,2)   NOT NULL,
  status      VARCHAR(16)     NOT NULL DEFAULT 'CREATED',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_user_created (user_id, created_at),
  CONSTRAINT chk_amount CHECK (amount >= 0),
  CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES student(id)
) ENGINE=InnoDB;
```

### 2.4 DML：增删改

```sql
-- 插入单行 / 多行
INSERT INTO shop.product (sku, name, price, stock) VALUES ('SKU001', '机械键盘', 399.00, 100);
INSERT INTO shop.product (sku, name, price, stock) VALUES
  ('SKU002', '鼠标', 99.00, 200),
  ('SKU003', '显示器', 1299.00, 50);

-- 主键/唯一键冲突时的两种写法
INSERT INTO shop.product (sku, name, price, stock)
VALUES ('SKU001', '机械键盘 Pro', 459.00, 120)
ON DUPLICATE KEY UPDATE name = VALUES(name), price = VALUES(price), stock = VALUES(stock);
-- 8.0.19+ 推荐用行别名写法（VALUES() 函数已不推荐）：
-- INSERT INTO shop.product (sku, name, price, stock) VALUES (...) AS new
-- ON DUPLICATE KEY UPDATE name = new.name, price = new.price, stock = new.stock;

INSERT IGNORE INTO shop.product (sku, name, price, stock) VALUES ('SKU001', '重复则忽略', 1.00, 1);
REPLACE INTO shop.product (sku, name, price, stock) VALUES ('SKU001', '替换', 1.00, 1);

-- 更新
UPDATE shop.product SET price = price * 0.9 WHERE status = 1;
UPDATE shop.product SET stock = stock - 1 WHERE id = 1 AND stock > 0;

-- 删除
DELETE FROM shop.product WHERE status = 0;
```

> **安全习惯**：`UPDATE`/`DELETE` 必须带 `WHERE`，执行前先用同条件 `SELECT COUNT(*)` 确认影响行数；大批量删除分批进行（`LIMIT 1000` 循环），避免长事务与锁表。

### 2.5 DQL：`SELECT` 基础

```sql
-- 基本查询：列、别名、去重、排序、分页、限制
SELECT id, name, price * 0.9 AS discount_price
FROM shop.product
WHERE status = 1 AND price >= 100
ORDER BY price DESC, id ASC
LIMIT 10 OFFSET 0;

SELECT DISTINCT status FROM shop.product;
```

**逻辑执行顺序**（理解 SQL 的关键）：

```text
FROM/JOIN → WHERE → GROUP BY → HAVING → SELECT（含窗口函数）→ DISTINCT → ORDER BY → LIMIT
```

- `WHERE` 在分组前过滤行，不能使用聚合函数和 `SELECT` 别名（标准 SQL 中如此；MySQL 对 `HAVING` 和 `ORDER BY` 别名更宽松）。
- `HAVING` 在分组后过滤组，可用聚合结果。
- `LIMIT` 在最后执行，深分页（`LIMIT 100000, 10`）代价高，见第 5 章优化。

### 2.6 聚合、分组与条件表达式

```sql
-- 聚合函数
SELECT COUNT(*) AS total,
       SUM(stock) AS total_stock,
       AVG(price) AS avg_price,
       MAX(price) AS max_price,
       MIN(price) AS min_price
FROM shop.product;

-- 分组 + HAVING
SELECT status, COUNT(*) AS cnt, AVG(price) AS avg_price
FROM shop.product
GROUP BY status
HAVING cnt > 0;

-- 条件表达式
SELECT id, name, price,
       CASE
         WHEN price >= 1000 THEN '高价'
         WHEN price >= 100  THEN '中价'
         ELSE '低价'
       END AS price_level,
       IFNULL(NULLIF(name, ''), '未命名') AS safe_name
FROM shop.product;

-- 常用流程/空值函数
SELECT COALESCE(NULL, NULL, 'default'),
       NULLIF(1, 1),
       IF(1 > 0, 'yes', 'no');
```

### 2.7 常用内置函数速查

| 类别 | 函数 | 示例 |
|---|---|---|
| 字符串 | `CONCAT`、`CONCAT_WS`、`SUBSTRING`、`LENGTH`、`CHAR_LENGTH`、`REPLACE`、`TRIM`、`UPPER/LOWER`、`INSTR`、`LEFT/RIGHT` | `CONCAT(first_name, ' ', last_name)` |
| 数值 | `ABS`、`ROUND`、`CEIL`、`FLOOR`、`MOD`、`POW`、`RAND` | `ROUND(price, 1)` |
| 日期时间 | `NOW`、`CURDATE`、`DATE_ADD`、`DATEDIFF`、`DATE_FORMAT`、`STR_TO_DATE`、`UNIX_TIMESTAMP`、`FROM_UNIXTIME` | `DATE_FORMAT(created_at, '%Y-%m-%d')` |
| 条件 | `IF`、`IFNULL`、`NULLIF`、`COALESCE`、`CASE` | `CASE WHEN ... END` |
| 类型转换 | `CAST`、`CONVERT` | `CAST('123' AS UNSIGNED)` |
| JSON | `JSON_EXTRACT`、`JSON_SET`、`JSON_CONTAINS`、`JSON_TABLE`、`->`、`->>` | `doc->>'$.name'` |
| 信息 | `DATABASE()`、`USER()`、`VERSION()`、`LAST_INSERT_ID()`、`ROW_COUNT()` | `SELECT LAST_INSERT_ID()` |

> **性能提示**：在 `WHERE` 的列上套函数（如 `WHERE DATE(created_at) = '2026-01-01'`）通常会导致索引失效，应改写为范围查询：`WHERE created_at >= '2026-01-01' AND created_at < '2026-01-02'`。

### 2.8 自检清单

- [ ] 能独立写出包含主键、唯一键、普通索引、默认值、注释的建表语句
- [ ] 能区分 `CHAR`/`VARCHAR`/`TEXT`、`DECIMAL`/`DOUBLE`、`DATETIME`/`TIMESTAMP`
- [ ] 能说清 `WHERE` 与 `HAVING`、`TRUNCATE` 与 `DELETE` 的区别
- [ ] 能写出分组聚合 + `CASE WHEN` 的统计 SQL

---

## 第 3 章 进阶 SQL

### 3.1 多表连接（JOIN）

先准备两张示例表（基于第 2 章 `shop` 库）：

```sql
CREATE TABLE shop.category (
  id   INT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(50)  NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB;

INSERT INTO shop.category (name) VALUES ('外设'), ('显示设备');

CREATE TABLE shop.product_v2 (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  category_id INT UNSIGNED    NULL,
  sku         VARCHAR(32)     NOT NULL,
  name        VARCHAR(128)    NOT NULL,
  price       DECIMAL(10,2)   NOT NULL DEFAULT 0.00,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sku (sku),
  KEY idx_category (category_id)
) ENGINE=InnoDB;

INSERT INTO shop.product_v2 (category_id, sku, name, price) VALUES
  (1, 'SKU001', '机械键盘', 399.00),
  (1, 'SKU002', '鼠标', 99.00),
  (2, 'SKU003', '显示器', 1299.00),
  (NULL, 'SKU004', '未分类商品', 59.00);
```

**JOIN 类型总览**：

| 类型 | 含义 | 结果特点 |
|---|---|---|
| `INNER JOIN` | 内连接，只返回两表都匹配的行 | 等价于 `JOIN` / 逗号连接 + `WHERE` |
| `LEFT JOIN` | 左外连接，左表全部保留，右表不匹配补 `NULL` | 右表条件放 `ON` 中，不要放 `WHERE`（否则退化为内连接） |
| `RIGHT JOIN` | 右外连接，右表全部保留 | 可用 `LEFT JOIN` 改写 |
| `CROSS JOIN` | 笛卡尔积 | 无 `ON` 条件，慎用 |
| `SELF JOIN` | 自连接，表与自身连接 | 求层级、上下级、比较同行 |
| `NATURAL JOIN` / `USING` | 自动按同名列连接 | 可读性差，生产少用 |

```sql
-- 内连接：有分类的商品及其分类名
SELECT p.id, p.name, c.name AS category_name
FROM shop.product_v2 p
JOIN shop.category c ON p.category_id = c.id;

-- 左连接：保留所有商品，包括未分类的（category_name 为 NULL）
SELECT p.id, p.name, c.name AS category_name
FROM shop.product_v2 p
LEFT JOIN shop.category c ON p.category_id = c.id;

-- 只查未分类商品（反连接写法）
SELECT p.id, p.name
FROM shop.product_v2 p
LEFT JOIN shop.category c ON p.category_id = c.id
WHERE c.id IS NULL;

-- 等价写法：NOT EXISTS（通常比 NOT IN 更安全，NOT IN 遇到 NULL 会返回空集）
SELECT p.id, p.name
FROM shop.product_v2 p
WHERE NOT EXISTS (
  SELECT 1 FROM shop.category c WHERE c.id = p.category_id
);

-- 自连接：员工与直属上级（示例）
CREATE TABLE shop.employee (
  id        INT PRIMARY KEY,
  name      VARCHAR(50),
  manager_id INT NULL
);
INSERT INTO shop.employee VALUES (1,'CEO',NULL),(2,'CTO',1),(3,'开发A',2);
SELECT e.name AS employee, m.name AS manager
FROM shop.employee e
LEFT JOIN shop.employee m ON e.manager_id = m.id;
```

**JOIN 执行原理（了解即可）**：

- 有可用索引时，MySQL 常用 **Nested Loop Join**：驱动表每取一行，去被驱动表按连接列索引查找（`ref`/`eq_ref`）。
- 无可用索引时，8.0.18+ 对等值连接使用 **Hash Join**（`EXPLAIN` 的 `Extra` 显示 `Using join buffer (hash join)`），旧版本为 Block Nested Loop。
- 小表驱动大表、连接列类型一致、连接列有索引，是 JOIN 优化的三要素。

### 3.2 子查询

```sql
-- 标量子查询：返回单值
SELECT name, price
FROM shop.product_v2
WHERE price > (SELECT AVG(price) FROM shop.product_v2);

-- IN / NOT IN 子查询
SELECT name FROM shop.product_v2
WHERE category_id IN (SELECT id FROM shop.category WHERE name = '外设');

-- EXISTS / NOT EXISTS（相关子查询）
SELECT c.name
FROM shop.category c
WHERE EXISTS (
  SELECT 1 FROM shop.product_v2 p WHERE p.category_id = c.id
);

-- FROM 子查询（派生表，必须起别名）
SELECT c.name, t.cnt
FROM shop.category c
JOIN (
  SELECT category_id, COUNT(*) AS cnt
  FROM shop.product_v2
  GROUP BY category_id
) t ON t.category_id = c.id;

-- 相关子查询：每个分类取价格最高的商品
SELECT p.name, p.price, p.category_id
FROM shop.product_v2 p
WHERE p.price = (
  SELECT MAX(p2.price) FROM shop.product_v2 p2 WHERE p2.category_id = p.category_id
);
```

**优化建议**：

- `IN` 子查询在 MySQL 8.0 中常被优化器改写为 **semi-join**（`EXPLAIN` 可能出现 `MATERIALIZED`、`FirstMatch`、`LooseScan` 等）。
- `NOT IN` 子查询若子查询结果含 `NULL`，整个条件为 UNKNOWN，结果为空；优先用 `NOT EXISTS` 或 `LEFT JOIN ... IS NULL`。
- 相关子查询对每行外层记录执行一次，数据量大时可改写为 `JOIN` + 分组聚合或窗口函数。

### 3.3 公共表表达式（CTE）

官方语法：`WITH [RECURSIVE] cte_name [(col_list)] AS (subquery) [, ...]`。

```sql
-- 普通 CTE：让复杂查询分段可读
WITH category_stats AS (
  SELECT category_id, COUNT(*) AS cnt, AVG(price) AS avg_price
  FROM shop.product_v2
  GROUP BY category_id
)
SELECT c.name, s.cnt, s.avg_price
FROM shop.category c
JOIN category_stats s ON s.category_id = c.id;

-- 多个 CTE：后面的 CTE 可以引用前面的 CTE
WITH a AS (SELECT 1 AS x),
     b AS (SELECT x + 1 AS y FROM a)
SELECT * FROM b;  -- 结果 2
```

**递归 CTE**（官方结构：非递归部分 `UNION ALL` 递归部分）：

```sql
-- 生成 1~10 的序列
WITH RECURSIVE seq (n) AS (
  SELECT 1
  UNION ALL
  SELECT n + 1 FROM seq WHERE n < 10
)
SELECT * FROM seq;

-- 组织架构向上遍历（从员工 3 找所有上级）
WITH RECURSIVE org AS (
  SELECT id, name, manager_id, 0 AS level
  FROM shop.employee
  WHERE id = 3
  UNION ALL
  SELECT e.id, e.name, e.manager_id, org.level + 1
  FROM shop.employee e
  JOIN org ON e.id = org.manager_id
)
SELECT * FROM org;
```

**递归 CTE 规则（官方要点）**：

- 必须写 `WITH RECURSIVE`（否则报 `ERROR 1146: Table 'cte_name' doesn't exist`）。
- 递归部分禁止：聚合函数、窗口函数、`GROUP BY`、`ORDER BY`、`DISTINCT`（但 `UNION DISTINCT` 允许，用于去重防死循环）。
- 递归部分只能引用 CTE 一次，且只能在 `FROM` 中，不能出现在子查询里，也不能放在 `LEFT JOIN` 右侧。
- 列类型由非递归部分决定，若递归后变长可能截断/报错，需在非递归部分用 `CAST` 加宽。
- 递归 CTE 的 `EXPLAIN` 行 `Extra` 会显示 `Recursive`。

### 3.4 窗口函数

窗口函数对一组相关行计算而不折叠行，语法：`函数() OVER (PARTITION BY ... ORDER BY ... ROWS/RANGE 帧)`。

```sql
-- 准备一组成绩数据
CREATE TABLE shop.score (
  id     INT PRIMARY KEY,
  class  VARCHAR(10),
  name   VARCHAR(20),
  score  INT
);
INSERT INTO shop.score VALUES
  (1,'一班','张三',90),(2,'一班','李四',85),(3,'一班','王五',90),
  (4,'二班','赵六',78),(5,'二班','钱七',88),(6,'二班','孙八',95);

-- 排序类：ROW_NUMBER / RANK / DENSE_RANK / NTILE
SELECT class, name, score,
       ROW_NUMBER() OVER (PARTITION BY class ORDER BY score DESC) AS rn,
       RANK()       OVER (PARTITION BY class ORDER BY score DESC) AS rk,
       DENSE_RANK() OVER (PARTITION BY class ORDER BY score DESC) AS drk,
       NTILE(2)     OVER (PARTITION BY class ORDER BY score DESC) AS bucket
FROM shop.score;

-- 聚合类：分组累计、占比、前后行比较
SELECT class, name, score,
       SUM(score)   OVER (PARTITION BY class) AS class_total,
       AVG(score)   OVER (PARTITION BY class) AS class_avg,
       SUM(score)   OVER (PARTITION BY class ORDER BY id) AS running_total,
       LAG(score)   OVER (PARTITION BY class ORDER BY id)  AS prev_score,
       LEAD(score)  OVER (PARTITION BY class ORDER BY id)  AS next_score,
       ROUND(score * 100.0 / SUM(score) OVER (PARTITION BY class), 2) AS pct
FROM shop.score;

-- 每组 Top N（经典用法）：每个班取前 2 名
WITH ranked AS (
  SELECT class, name, score,
         ROW_NUMBER() OVER (PARTITION BY class ORDER BY score DESC) AS rn
  FROM shop.score
)
SELECT class, name, score FROM ranked WHERE rn <= 2;

-- 去重：重复数据只保留 id 最小的一条
DELETE s FROM shop.score s
JOIN (
  SELECT class, name, MIN(id) AS keep_id
  FROM shop.score GROUP BY class, name
) t ON s.class = t.class AND s.name = t.name AND s.id > t.keep_id;
```

**常用窗口函数分类**：

| 类别 | 函数 |
|---|---|
| 排序 | `ROW_NUMBER()`、`RANK()`、`DENSE_RANK()`、`NTILE(n)`、`PERCENT_RANK()`、`CUME_DIST()` |
| 取值 | `LAG()`、`LEAD()`、`FIRST_VALUE()`、`LAST_VALUE()`、`NTH_VALUE()` |
| 聚合 | `SUM/AVG/COUNT/MIN/MAX() OVER (...)` |
| 分帧 | `ROWS BETWEEN ... AND ...`、`RANGE BETWEEN ... AND ...`（默认 `RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW`） |

> 窗口函数在 `WHERE`/`GROUP BY`/`HAVING` 之后、`ORDER BY`/`LIMIT` 之前计算，所以**不能直接写在 `WHERE` 中**，需要包一层子查询或 CTE。

### 3.5 集合运算：UNION

```sql
-- UNION 去重（隐含排序/哈希去重），UNION ALL 保留重复、更快
SELECT name FROM shop.category
UNION
SELECT name FROM shop.product_v2;

SELECT 'category' AS source, COUNT(*) FROM shop.category
UNION ALL
SELECT 'product', COUNT(*) FROM shop.product_v2;

-- 交集/差集（8.0.31+ 支持 INTERSECT / EXCEPT）
-- SELECT id FROM a INTERSECT SELECT id FROM b;
-- SELECT id FROM a EXCEPT SELECT id FROM b;
```

> 8.4 支持 `INTERSECT` 和 `EXCEPT`（8.0.31 引入）；旧版本用 `INNER JOIN` / `LEFT JOIN ... IS NULL` 模拟。参与 `UNION` 的列数必须相同，列类型由优化器兼容推导。

### 3.6 视图、存储过程、函数与触发器

```sql
-- 视图：虚拟表，简化查询、限制列暴露
CREATE OR REPLACE VIEW shop.v_product_category AS
SELECT p.id, p.sku, p.name, p.price, c.name AS category_name
FROM shop.product_v2 p
LEFT JOIN shop.category c ON p.category_id = c.id;

SELECT * FROM shop.v_product_category WHERE price > 100;

-- 存储过程
DELIMITER //
CREATE PROCEDURE shop.p_add_product(
  IN  p_sku   VARCHAR(32),
  IN  p_name  VARCHAR(128),
  IN  p_price DECIMAL(10,2)
)
BEGIN
  DECLARE v_cnt INT DEFAULT 0;
  SELECT COUNT(*) INTO v_cnt FROM shop.product_v2 WHERE sku = p_sku;
  IF v_cnt > 0 THEN
    UPDATE shop.product_v2 SET name = p_name, price = p_price WHERE sku = p_sku;
  ELSE
    INSERT INTO shop.product_v2 (sku, name, price) VALUES (p_sku, p_name, p_price);
  END IF;
END //
DELIMITER ;

CALL shop.p_add_product('SKU005', '音箱', 199.00);

-- 存储函数（注意：默认开启 binlog 时需设置 log_bin_trust_function_creators 或声明 DETERMINISTIC）
DELIMITER //
CREATE FUNCTION shop.f_price_with_tax(p DECIMAL(10,2))
RETURNS DECIMAL(10,2)
DETERMINISTIC
BEGIN
  RETURN ROUND(p * 1.13, 2);
END //
DELIMITER ;

SELECT shop.f_price_with_tax(100.00); -- 113.00

-- 触发器：在插入前自动校验/补全
DELIMITER //
CREATE TRIGGER shop.trg_product_before_insert
BEFORE INSERT ON shop.product_v2
FOR EACH ROW
BEGIN
  IF NEW.price < 0 THEN
    SET NEW.price = 0;
  END IF;
END //
DELIMITER ;

-- 查看/删除对象
SHOW PROCEDURE STATUS WHERE Db = 'shop';
SHOW TRIGGERS FROM shop;
DROP PROCEDURE IF EXISTS shop.p_add_product;
DROP VIEW IF EXISTS shop.v_product_category;
```

> **工程建议**：互联网业务通常把复杂逻辑放在应用层，存储过程/触发器不利于调试、版本管理和分库分表；但在批量数据处理、强一致审计场景仍有价值。触发器对 DML 有隐式开销，且 MySQL 触发器只能对同一表使用 `BEFORE/AFTER` 一种时机，不能保证跨表复杂事务逻辑。

### 3.7 自检清单

- [ ] 能区分并手写 `INNER/LEFT/RIGHT JOIN` 与反连接查询
- [ ] 能说出 `NOT IN` 遇到 `NULL` 的问题及替代方案
- [ ] 能写普通 CTE 与递归 CTE（序列生成、树遍历）
- [ ] 能用 `ROW_NUMBER` 解决 Top N 与去重问题
- [ ] 知道视图、存储过程、函数、触发器各自的适用场景

---

## 第 4 章 索引原理与设计

### 4.1 为什么需要索引

- 索引是存储引擎用于快速定位记录的**数据结构**（InnoDB 中为 B+Tree）。
- 没有索引时查询走全表扫描（`type=ALL`），复杂度 O(N)；有合适索引时近似 O(log N)。
- 代价：索引占用磁盘与内存（Buffer Pool）、降低写入速度（每次 DML 要维护所有相关索引）、统计信息维护成本。**不是索引越多越好**。

### 4.2 B+Tree 结构（以 InnoDB 为例）

- InnoDB 以**页（page）**为最小 I/O 单位，默认 `innodb_page_size = 16384`（16 KB）。
- B+Tree 特点：非叶子节点只存键与子节点指针；叶子节点存数据/主键并按键有序，通过双向链表相连；所有叶子节点在同一层，树高通常 2~4 层。
- 一次 16 KB 页可容纳约上千个键（BIGINT 主键约 8 字节 + 指针），因此 3 层 B+Tree 可索引千万级数据，点查只需 3 次左右的页访问（上层页常驻内存）。
- 范围查询优势：定位到起点叶子节点后沿链表顺序扫描，避免随机 I/O。

> 官方页面：<https://dev.mysql.com/doc/refman/8.4/en/innodb-index-types.html>、<https://dev.mysql.com/doc/refman/8.4/en/innodb-physical-structure.html>

### 4.3 聚簇索引与二级索引

| 概念 | 说明 |
|---|---|
| 聚簇索引（Clustered Index） | 叶子节点直接存储**整行数据**的索引，每表只有一个 |
| 主键索引 | 有 `PRIMARY KEY` 时，InnoDB 用主键作为聚簇索引 |
| 无主键时 | 选第一个所有列均为 `NOT NULL` 的 `UNIQUE` 索引作为聚簇索引 |
| 都没有时 | InnoDB 生成隐藏的 `GEN_CLUST_INDEX`（6 字节 row ID）作为聚簇索引 |
| 二级索引（Secondary Index） | 叶子节点存**索引列 + 主键值**，不含完整行 |
| 回表 | 通过二级索引找到主键后，再回聚簇索引查完整行（多一次 B+Tree 查找） |
| 覆盖索引 | 查询需要的列都在二级索引中，无需回表，`EXPLAIN` 的 `Extra` 显示 `Using index` |

**对建表的影响**：

- 主键应**短、自增、少变更**：主键值会复制到每个二级索引叶子节点；UUID/随机字符串主键会导致页分裂和写放大，且占用更多索引空间。
- 业务主键（如订单号）可做 `UNIQUE` 二级索引，内部仍用自增 `BIGINT` 做聚簇索引。
- 二级索引的查询代价 = 二级索引查找 + 回表（除非覆盖索引）。

```sql
-- 示例：id 为主键（聚簇索引），uk_sku 为二级索引
-- 查询 SELECT id, name, price FROM product WHERE sku = 'SKU001'
-- 执行路径：uk_sku 找到主键 id → 回表读完整行 → 返回

-- 覆盖索引：只查索引中已有的列（id 是主键天然在二级索引中）
EXPLAIN SELECT id, sku FROM shop.product_v2 WHERE sku = 'SKU001';
-- Extra: Using index

-- 需要回表：name 不在 uk_sku 中
EXPLAIN SELECT id, sku, name FROM shop.product_v2 WHERE sku = 'SKU001';
-- Extra: NULL（或 Using where）
```

### 4.4 索引类型

| 类型 | 关键字 | 说明 |
|---|---|---|
| 主键索引 | `PRIMARY KEY` | 聚簇索引，唯一非空 |
| 唯一索引 | `UNIQUE KEY` | 保证唯一，允许一个或多个 NULL（多个 NULL 不冲突） |
| 普通索引 | `KEY` / `INDEX` | 最常用，加速查询 |
| 联合索引 | `KEY (col1, col2, col3)` | 多列按顺序组成一个 B+Tree，遵循最左前缀 |
| 前缀索引 | `KEY (name(10))` | 对字符串前 N 个字符建索引，节省空间但无法用于覆盖索引与排序 |
| 全文索引 | `FULLTEXT` | 用于文本分词检索（InnoDB 支持），语法 `MATCH ... AGAINST` |
| 空间索引 | `SPATIAL` | 用于几何类型，`R-Tree` |
| 函数索引 | `KEY ((expr))` | 8.0.13+ 对表达式建索引，例如 `KEY idx_month ((MONTH(created_at)))` |
| 降序索引 | `KEY (col DESC)` | 8.0+ 真正生效的降序索引，优化 `ORDER BY col DESC` |
| 不可见索引 | `INVISIBLE` | 8.0+ 让优化器忽略该索引，用于安全下线索引 |

```sql
-- 联合索引（顺序很重要）
ALTER TABLE shop.product_v2 ADD INDEX idx_cat_price_name (category_id, price, name);

-- 前缀索引
ALTER TABLE shop.product_v2 ADD INDEX idx_name_prefix (name(10));

-- 函数索引（需 8.0.13+）
ALTER TABLE shop.orders ADD INDEX idx_orders_month ((MONTH(created_at)));

-- 不可见索引与切换
ALTER TABLE shop.product_v2 ALTER INDEX idx_name_prefix INVISIBLE;
ALTER TABLE shop.product_v2 ALTER INDEX idx_name_prefix VISIBLE;

-- 查看索引基数（区分度）
SHOW INDEX FROM shop.product_v2;
ANALYZE TABLE shop.product_v2; -- 更新统计信息
```

### 4.5 联合索引与最左前缀原则

联合索引 `(a, b, c)` 的 B+Tree 按 `a` 排序，`a` 相同按 `b` 排序，`a、b` 相同按 `c` 排序。因此：

- 能命中索引的条件：`a`、`a AND b`、`a AND b AND c`，以及 `a` 的最左前缀范围。
- 不能跳过前导列：`WHERE b = 1`、`WHERE b = 1 AND c = 2` 无法使用该联合索引（除非触发索引跳跃扫描 `Using index for skip scan`，或能走覆盖索引全扫描）。
- **范围列之后的列无法继续用于索引查找**：`WHERE a = 1 AND b > 10 AND c = 5` 中，`c` 只能在索引条件下推（ICP）中过滤，不能作为查找边界。
- 排序/分组也遵循最左前缀：`ORDER BY a, b` 可避免 `Using filesort`，`ORDER BY b, a` 不行。

```sql
-- 已有索引 idx_cat_price_name (category_id, price, name)
-- 能用：等值 + 范围
EXPLAIN SELECT * FROM shop.product_v2
WHERE category_id = 1 AND price > 100 AND name LIKE '机械%';
-- key = idx_cat_price_name，key_len 用到 category_id + price

-- 不能用（跳过前导列 category_id）
EXPLAIN SELECT * FROM shop.product_v2 WHERE price > 100;
-- 可能全表扫描，或 Using index for skip scan（覆盖/基数条件合适时）

-- 范围列后的 name 只能过滤，不能缩小索引范围
-- 设计建议：等值列放前、范围列放后、排序列与等值列组合
```

### 4.6 索引失效的常见场景

| 场景 | 例子 | 原因 / 改写 |
|---|---|---|
| 列上做函数/运算 | `WHERE YEAR(created_at) = 2026`、`WHERE id + 1 = 10` | 改写为范围：`created_at >= '2026-01-01' AND created_at < '2027-01-01'` |
| 隐式类型转换 | 字符串列 `WHERE phone = 13800000000`（不加引号） | 字符串列用字符串常量；字符集/排序规则不一致也会失效 |
| 隐式字符集/排序规则不一致 | `utf8mb4` 列与 `utf8mb3` 列 JOIN | 统一表与连接列字符集排序规则 |
| 前导模糊匹配 | `WHERE name LIKE '%键盘'` | 无法利用 B+Tree 前缀；可考虑倒序索引或全文索引 |
| `OR` 连接非索引列 | `WHERE sku = 'A' OR remark = 'x'` | 改写为 `UNION ALL` 或为两列分别建索引（`index_merge`） |
| `NOT IN` / `<>` / `NOT LIKE` | 取反条件 | 优化器可能放弃索引走全扫描；尽量改为正向条件或覆盖索引 |
| 联合索引不满足最左前缀 | 索引 `(a,b)`，查 `WHERE b = 1` | 见 4.5 |
| 范围条件之后的列 | `WHERE a = 1 AND b > 1 AND c = 1` | `c` 不能做索引定位；调整索引顺序 |
| `IS NULL` / `IS NOT NULL` | 视数据分布而定 | 可能走索引也可能全表扫描，以 `EXPLAIN` 为准 |
| 优化器认为全表更快 | 返回行占比大（如 >20~30%）、表很小 | 统计信息或成本模型决定；`ANALYZE TABLE` 更新统计 |

### 4.7 索引设计原则

1. **先有查询，再有索引**：根据高频 SQL 的 `WHERE`、`ORDER BY`、`GROUP BY`、`JOIN` 列设计，而不是给每个列都建索引。
2. **高区分度列优先**：联合索引中把选择性高（不同值多）的等值列放前面。
3. **等值列在前、范围列在后、排序列紧跟等值列**。
4. **用覆盖索引减少回表**：把高频查询的少量返回列纳入联合索引尾部（注意索引膨胀）。
5. **控制索引数量**：单表一般不超过 5~6 个索引，写多读少的表更少。
6. **主键短小自增**：避免 UUID/随机串作聚簇索引；业务唯一键用二级唯一索引。
7. **长字符串用前缀索引**，并评估区分度（`COUNT(DISTINCT LEFT(col, n)) / COUNT(*)`）。
8. **定期清理冗余索引**：`(a)` 与 `(a, b)` 同时存在时，`(a)` 可能是冗余的（除非需要更短的索引做覆盖或排序）。
9. **上线前用 `EXPLAIN` 验证**，下线索引用 `INVISIBLE` 观察一段时间再 `DROP`。
10. **索引字段尽量 `NOT NULL` 且类型与查询参数一致**。

```sql
-- 评估前缀索引长度
SELECT COUNT(DISTINCT LEFT(name, 4)) / COUNT(*) AS sel4,
       COUNT(DISTINCT LEFT(name, 8)) / COUNT(*) AS sel8,
       COUNT(DISTINCT name) / COUNT(*) AS sel_full
FROM shop.product_v2;

-- 查看冗余/未使用索引（Performance Schema）
SELECT * FROM sys.schema_redundant_indexes;
SELECT * FROM sys.schema_unused_indexes;
```

### 4.8 自检清单

- [ ] 能画出聚簇索引与二级索引的叶子节点内容，并解释“回表”
- [ ] 能说明为什么自增短主键比 UUID 更适合 InnoDB
- [ ] 能根据 SQL 设计联合索引顺序并解释最左前缀
- [ ] 能列举至少 6 种索引失效场景及改写方法
- [ ] 会用 `SHOW INDEX`、`ANALYZE TABLE` 和 `sys` 库检查索引

---

## 第 5 章 EXPLAIN 与查询优化

### 5.1 EXPLAIN 基础

`EXPLAIN` 适用于 `SELECT`、`DELETE`、`INSERT`、`REPLACE`、`UPDATE`，输出每张表的访问信息（按实际读取顺序排列）。

```sql
EXPLAIN SELECT p.name, c.name
FROM shop.product_v2 p
JOIN shop.category c ON p.category_id = c.id
WHERE p.price > 100;

-- 其他格式
EXPLAIN FORMAT=JSON SELECT * FROM shop.product_v2 WHERE sku = 'SKU001';
EXPLAIN FORMAT=TREE SELECT * FROM shop.product_v2 WHERE sku = 'SKU001';
EXPLAIN ANALYZE SELECT * FROM shop.product_v2 WHERE sku = 'SKU001'; -- 8.0.18+ 实际执行并给出耗时
```

### 5.2 EXPLAIN 输出列详解（官方 Table 10.1）

| 列 | 含义 | 关注点 |
|---|---|---|
| `id` | `SELECT` 序号，`NULL` 表示 UNION 结果 | 同 id 为同一查询块；id 越大越先执行（通常） |
| `select_type` | `SIMPLE` / `PRIMARY` / `UNION` / `DEPENDENT SUBQUERY` / `DERIVED` / `MATERIALIZED` / `UNCACHEABLE SUBQUERY` 等 | 出现 `DEPENDENT` 常意味着相关子查询 |
| `table` | 表名或别名，`<unionM,N>`、`<derivedN>` | 看驱动表是谁 |
| `partitions` | 命中的分区 | 验证分区裁剪 |
| `type` | 访问类型（见 5.3） | 核心指标，至少 `range`，最好 `ref`/`eq_ref`/`const` |
| `possible_keys` | 可能用到的索引 | 为 NULL 说明没有可用索引 |
| `key` | 实际选择的索引 | 为 NULL 说明未用索引 |
| `key_len` | 使用的索引长度 | 判断联合索引用了几列 |
| `ref` | 与索引比较的列/常量 | 等值匹配情况 |
| `rows` | 预估扫描行数 | 越少越好；`rows` 乘积估算 join 检查行数 |
| `filtered` | 存储引擎返回后按表条件过滤的百分比 | 与 `rows` 相乘估算最终行数 |
| `Extra` | 额外信息（见 5.4） | 重点看 `Using filesort`、`Using temporary`、`Using index` |

### 5.3 type 访问类型（从好到差）

| type | 含义 | 示例 |
|---|---|---|
| `system` | 表只有一行，系统表特例 | 常量表 |
| `const` | 主键或唯一索引等值匹配最多一行 | `WHERE id = 1` |
| `eq_ref` | 唯一索引等值连接，每次连接只匹配一行 | 主表 JOIN 主键表 |
| `ref` | 非唯一索引等值匹配 | `WHERE category_id = 1` |
| `fulltext` | 全文索引检索 | `MATCH ... AGAINST` |
| `ref_or_null` | 类似 `ref` 且额外查 NULL | `WHERE col = 1 OR col IS NULL` |
| `index_merge` | 合并多个索引（交集/并集） | `OR` 条件各自有索引 |
| `unique_subquery` / `index_subquery` | `IN` 子查询用唯一/普通索引 | 子查询优化 |
| `range` | 索引范围扫描 | `BETWEEN`、`>`、`IN`、前缀 `LIKE 'abc%'` |
| `index` | 全索引扫描（比 ALL 快，因为只读索引树） | 覆盖索引全扫描 |
| `ALL` | 全表扫描 | 无索引或优化器放弃索引 |

> 优化目标：大表查询尽量达到 `range` 及以上；出现 `ALL` 时检查索引、统计信息与 SQL 写法。`rows` 和 `filtered` 是估算值，不等于实际行数。

### 5.4 Extra 常见值解读（官方）

| Extra | 含义 | 优化建议 |
|---|---|---|
| `Using index` | 覆盖索引，无需回表 | 好现象 |
| `Using index condition` | 索引条件下推（ICP），在存储引擎层过滤 | 通常可接受；注意范围列后的条件 |
| `Using where` | Server 层对存储引擎返回的行再做 WHERE 过滤 | 若同时 `type=ALL` 需考虑加索引 |
| `Using filesort` | 无法用索引顺序，需要额外排序 | 让 `ORDER BY` 列走索引最左前缀 |
| `Using temporary` | 使用临时表（常见于 `GROUP BY`/`DISTINCT`/`UNION`） | 优化分组列索引或改写 |
| `Using join buffer (hash join)` | 被驱动表无索引，使用哈希连接 | 为连接列建索引或调小驱动表 |
| `Using join buffer (Block Nested Loop)` | 旧式块嵌套循环连接 | 8.0.18+ 等值连接优先 Hash Join |
| `Using index for group-by` | 松散索引扫描（LooseScan）完成分组 | 好现象 |
| `Using index for skip scan` | 索引跳跃扫描（8.0.13+） | 跳过前导列时的优化，仍需评估效率 |
| `Using MRR` | 多范围读优化（Multi-Range Read） | 减少随机 I/O |
| `Select tables optimized away` | 优化器直接由索引统计得出结果（如 `MIN/MAX` 走索引） | 好现象 |
| `Not exists` | 左连接反连接优化 | 好现象 |
| `Using index for group-by` | 同上 | — |
| `Recursive` | 递归 CTE 的递归部分 | 关注递归深度与 `cte_max_recursion_depth` |
| `Backward index scan` | 降序扫描索引 | `ORDER BY ... DESC` 利用索引 |
| `Impossible WHERE` | WHERE 条件恒假，不扫描 | 检查条件 |
| `Distinct` | 去重优化，找到第一个匹配即停止 | 好现象 |

### 5.5 慢查询日志与定位工具

```sql
-- 查看慢查询相关变量
SHOW VARIABLES LIKE 'slow_query_log%';
SHOW VARIABLES LIKE 'long_query_time';
SHOW VARIABLES LIKE 'log_queries_not_using_indexes';

-- 开启慢查询日志（全局动态变量）
SET GLOBAL slow_query_log = ON;
SET GLOBAL long_query_time = 1;              -- 单位秒，可带小数
SET GLOBAL log_output = 'TABLE';             -- 输出到 mysql.slow_log 或 FILE

-- 查看最近慢查询
SELECT start_time, query_time, rows_examined, rows_sent, db, sql_text
FROM mysql.slow_log ORDER BY start_time DESC LIMIT 10;
```

- `mysqldumpslow`（MySQL 自带）或 `pt-query-digest`（Percona Toolkit）聚合分析慢日志。
- `SHOW FULL PROCESSLIST` / `information_schema.PROCESSLIST`：查看当前会话与阻塞。
- `SHOW PROFILE` 在 8.0 已废弃，性能分析请使用 **Performance Schema**（`performance_schema.events_statements_summary_by_digest`）。
- 优化器追踪：

```sql
SET optimizer_trace = 'enabled=on';
SELECT * FROM shop.product_v2 WHERE category_id = 1 AND price > 100;
SELECT trace FROM information_schema.OPTIMIZER_TRACE\G
SET optimizer_trace = 'enabled=off';
```

### 5.6 常见慢查询优化手段

| 问题 | 现象 | 优化方法 |
|---|---|---|
| 深分页 | `LIMIT 100000, 10` 慢 | 延迟关联：先用覆盖索引查主键再回表；或基于游标（`WHERE id > last_id LIMIT 10`） |
| 函数导致索引失效 | `WHERE DATE(created_at)=...` | 改为范围条件 |
| 大 `OFFSET` / 大 `IN` 列表 | 解析与回表成本高 | 拆批、改用 JOIN 临时表 |
| 排序/分组临时表 | `Using filesort` / `Using temporary` | 联合索引覆盖 `WHERE + ORDER BY`；减少 `SELECT *` |
| 子查询逐行执行 | `DEPENDENT SUBQUERY` | 改写为 JOIN / 窗口函数 / 派生表物化 |
| 隐式类型转换 | 索引失效 | 参数类型与列类型一致 |
| 统计信息过旧 | 优化器选错索引 | `ANALYZE TABLE`、调整 `innodb_stats_auto_recalc` |
| 锁等待 | 响应慢但单条 SQL 不慢 | 查 `performance_schema.data_lock_waits`、缩短事务、走覆盖索引减少锁范围 |
| 大量回表 | 随机 I/O 高 | 覆盖索引、减少返回列、`SELECT` 只取必要列 |

```sql
-- 深分页优化：延迟关联
-- 慢：SELECT * FROM shop.orders ORDER BY id LIMIT 100000, 10;
SELECT o.*
FROM shop.orders o
JOIN (SELECT id FROM shop.orders ORDER BY id LIMIT 100000, 10) t ON o.id = t.id;

-- 游标分页（推荐给列表接口）
SELECT * FROM shop.orders WHERE id > 100000 ORDER BY id LIMIT 10;

-- 用 EXPLAIN ANALYZE 对比优化前后实际耗时（8.0.18+）
EXPLAIN ANALYZE SELECT * FROM shop.product_v2 WHERE category_id = 1 ORDER BY price;
```

> 官方 Workbench 教程中的经典案例：`WHERE YEAR(o_orderdate) = 1992 AND MONTH(o_orderdate) = 4` 无法用索引，改写为 `BETWEEN '1992-04-01' AND '1992-04-30'` 后 `type` 从 `ALL` 变为 `range`；复合索引把范围列放最后（`o_clerk` 在前、`o_orderdate` 在后），扫描行数从百万级降到几十行。参考：<https://dev.mysql.com/doc/workbench/en/wb-tutorial-visual-explain-dbt3.html>

### 5.7 自检清单

- [ ] 能独立读懂一行 `EXPLAIN` 的 `type/key/key_len/rows/filtered/Extra`
- [ ] 能判断 `Using index`、`Using index condition`、`Using where` 的区别
- [ ] 会开启慢查询日志并用 `mysqldumpslow` 或 `mysql.slow_log` 定位
- [ ] 能说出深分页、函数失效、`NOT IN`、子查询的改写方案

---

## 第 6 章 事务、锁与 MVCC

### 6.1 事务与 ACID

事务是一组要么全部成功、要么全部回滚的 SQL 操作。MySQL 默认 `autocommit = 1`，每条独立语句自成一个事务；显式事务用 `BEGIN` / `START TRANSACTION` 开启。

```sql
SELECT @@autocommit; -- 1

START TRANSACTION;            -- 或 BEGIN
UPDATE shop.product_v2 SET price = price - 10 WHERE sku = 'SKU001';
INSERT INTO shop.product_v2 (sku, name, price) VALUES ('SKU006', '键盘托', 39.00);
SAVEPOINT sp1;                -- 保存点
UPDATE shop.product_v2 SET stock = 1 WHERE sku = 'SKU002'; -- 假设有 stock 列
ROLLBACK TO SAVEPOINT sp1;    -- 只回滚到保存点，前面的修改保留
COMMIT;                       -- 提交

-- 显式只读事务 / 一致性快照事务
START TRANSACTION READ ONLY;
START TRANSACTION WITH CONSISTENT SNAPSHOT;  -- 立即建立快照，而不是等第一次 SELECT
```

**ACID 在 InnoDB 中的实现**：

| 特性 | 含义 | InnoDB 实现机制 |
|---|---|---|
| Atomicity 原子性 | 事务内操作要么全做要么全不做 | **undo log**（回滚日志）记录反向操作，回滚时按 undo 恢复 |
| Consistency 一致性 | 数据满足约束与业务规则 | 约束（主键/唯一/外键/CHECK）+ 应用层逻辑 + 事务隔离共同保证 |
| Isolation 隔离性 | 并发事务互不干扰 | **MVCC（Read View + undo 版本链）** + 锁（记录锁/间隙锁/next-key lock） |
| Durability 持久性 | 提交后即使宕机也不丢 | **redo log**（WAL，先写日志再刷脏页）+ doublewrite buffer |

> 注意：**DDL 会隐式提交**当前事务（`CREATE`、`ALTER`、`DROP`、`TRUNCATE` 等），不要在长事务中混入 DDL。`TRUNCATE` 无法回滚。

### 6.2 隔离级别

SQL 标准定义 4 种隔离级别，InnoDB 全部支持，**默认 `REPEATABLE READ`**（`transaction_isolation`）。

| 隔离级别 | 脏读 Dirty Read | 不可重复读 Non-repeatable Read | 幻读 Phantom Read | 说明 |
|---|---|---|---|---|
| `READ UNCOMMITTED` | 可能 | 可能 | 可能 | 能读到未提交数据，几乎不用 |
| `READ COMMITTED` | 不会 | 可能 | 可能（当前读出现） | 每次一致读建立**新快照**；不加间隙锁（外键/唯一性检查除外）；只支持 row-based binlog |
| `REPEATABLE READ`（默认） | 不会 | 不会 | 快照读基本避免；当前读靠 next-key lock 避免 | 快照由事务内**首次一致读**建立，之后复用 |
| `SERIALIZABLE` | 不会 | 不会 | 不会 | `autocommit` 关闭时普通 `SELECT` 隐式转为 `SELECT ... FOR SHARE` |

```sql
-- 查看与设置隔离级别
SELECT @@transaction_isolation;
SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
SET GLOBAL TRANSACTION ISOLATION LEVEL READ COMMITTED;  -- 影响新连接

-- 只对下一个事务生效
SET TRANSACTION ISOLATION LEVEL READ COMMITTED;
START TRANSACTION;
-- ...
COMMIT;
```

**官方要点（8.4 `innodb-transaction-isolation-levels.html`）**：

- **REPEATABLE READ**：同一事务内多次一致读看到同一快照。锁定读（`FOR UPDATE` / `FOR SHARE`）在**唯一索引 + 唯一搜索条件**时只锁匹配记录，不加间隙锁；其他搜索条件使用 gap lock / next-key lock 阻止其他事务插入。官方**不建议**在 RR 事务中混用锁定语句与非锁定 `SELECT`（可能看到锁定读读到的较新数据）。
- **READ COMMITTED**：每次一致读都读取最新已提交快照；除外键约束与重复键检查外不使用 gap lock，因此锁范围更小、并发更高，但可能出现不可重复读与幻读（当前读），需要应用层接受或额外加锁。`binlog_format=MIXED` 时在 RC 下会自动使用 row-based 格式。
- **READ UNCOMMITTED**：会出现脏读，仅在特殊统计/调试场景考虑。
- **SERIALIZABLE**：并发度最低，所有普通 `SELECT` 在非自动提交事务中变为 `SELECT ... FOR SHARE`。

### 6.3 MVCC 与一致性读（快照读）

**一致性读（consistent read）** 指 InnoDB 通过多版本向查询呈现某个时间点的快照：可见该时间点之前已提交事务的变更，不可见之后提交或未提交事务的变更；**例外**是能看到本事务之前语句所做的修改。普通 `SELECT` 默认就是一致性读，**不加任何锁**。

**实现三要素**：

1. **隐藏列**：InnoDB 聚簇索引每行有 `DB_TRX_ID`（6 字节，最后修改该行的事务 ID）、`DB_ROLL_PTR`（7 字节，指向 undo log 版本链）、`DB_ROW_ID`（6 字节，仅无主键/无合适唯一键时存在）。
2. **undo log 版本链**：每次 `UPDATE`/`DELETE` 把旧版本写入 undo log，当前记录通过 `DB_ROLL_PTR` 串起历史版本。
3. **Read View**：事务进行一致性读时生成，核心字段：

| 字段 | 含义 |
|---|---|
| `m_ids` | 生成快照时活跃（未提交）的事务 ID 列表 |
| `min_trx_id` | `m_ids` 中最小事务 ID |
| `max_trx_id` | 生成快照时系统将分配的下一个事务 ID（即最大已提交/活跃 ID + 1） |
| `creator_trx_id` | 创建该 Read View 的事务 ID |

**可见性判断**（对行的 `DB_TRX_ID`）：

- 等于 `creator_trx_id` → 自己改的，可见；
- 小于 `min_trx_id` → 生成快照前已提交，可见；
- 大于等于 `max_trx_id` → 快照之后才开启的事务，不可见；
- 在 `m_ids` 中 → 当时未提交，不可见；
- 否则 → 当时已提交，可见。
- 不可见时沿 `DB_ROLL_PTR` 找 undo 中的上一个版本继续判断，直到找到可见版本或链尾。

**RR 与 RC 的核心区别**：RR 只在事务第一次一致读时创建 Read View，之后所有一致读复用它；RC 每次一致读都重新创建 Read View。`START TRANSACTION WITH CONSISTENT SNAPSHOT` 会立即创建快照（RR 下）。

**快照读 vs 当前读**：

| 类型 | 语句 | 读什么 | 加锁 |
|---|---|---|---|
| 快照读 | 普通 `SELECT` | Read View 对应的历史版本 | 不加锁 |
| 当前读 | `SELECT ... FOR UPDATE` / `FOR SHARE`、`UPDATE`、`DELETE`、`INSERT` | 最新已提交版本（及自己的修改） | 加共享/排他锁 |

```sql
-- 经典现象演示（两个会话，RR 默认级别）
-- 会话 A
START TRANSACTION;
SELECT price FROM shop.product_v2 WHERE sku = 'SKU001';  -- 399
-- 会话 B
START TRANSACTION;
UPDATE shop.product_v2 SET price = 459 WHERE sku = 'SKU001';
COMMIT;
-- 会话 A 再次快照读：仍是 399（可重复读）
SELECT price FROM shop.product_v2 WHERE sku = 'SKU001';  -- 399
-- 会话 A 当前读：看到最新已提交的 459（并加锁）
SELECT price FROM shop.product_v2 WHERE sku = 'SKU001' FOR UPDATE; -- 459
COMMIT;
```

**官方补充（8.4 `innodb-consistent-read.html`）**：

- 普通 `SELECT` 看不到其他事务新提交的行，但该行的 `UPDATE`/`DELETE` 可以作用在最新版本上，并使其对本事务的后续读可见（这正是“当前读 + 快照读混用”容易困惑的原因）。
- `INSERT ... SELECT`、`UPDATE ... (SELECT)`、`CREATE TABLE ... SELECT` 默认使用更强的锁，其中 `SELECT` 部分行为类似 RC。
- 在 `DROP TABLE`、复制式 `ALTER TABLE` 等 DDL 下，一致性读可能失效并报 `ER_TABLE_DEF_CHANGED`（表定义已变更）。

### 6.4 锁定读语法

```sql
-- 排他锁（写锁）：锁定匹配行，阻止其他事务加 S/X 锁
SELECT * FROM shop.product_v2 WHERE sku = 'SKU001' FOR UPDATE;

-- 共享锁（读锁）：多个事务可同时持有，阻止排他锁
SELECT * FROM shop.product_v2 WHERE sku = 'SKU001' FOR SHARE;

-- 8.0+ 锁定读选项
SELECT * FROM shop.product_v2 WHERE sku = 'SKU001' FOR UPDATE NOWAIT;       -- 拿不到锁立即报错，不等待
SELECT * FROM shop.product_v2 WHERE id = 1 FOR UPDATE SKIP LOCKED;          -- 跳过已锁行（适合队列/任务表）

-- 8.0.22+ 指定锁定哪张表（JOIN 时避免误锁）
SELECT * FROM shop.product_v2 p
JOIN shop.category c ON p.category_id = c.id
WHERE p.id = 1
FOR UPDATE OF p;
```

> `FOR SHARE` 等价旧写法 `LOCK IN SHARE MODE`（8.0 已弃用）；`FOR UPDATE` 对应 X 锁。使用 `SKIP LOCKED` 读取到的是“部分结果”，不适合需要完整一致结果的业务查询，常用于抢占式任务队列。

### 6.5 InnoDB 锁类型全景

| 锁类型 | 粒度 | 说明 |
|---|---|---|
| 共享锁 S（Shared） | 行/记录 | 读锁，多个事务可同时持有 |
| 排他锁 X（Exclusive） | 行/记录 | 写锁，与任何 S/X 锁冲突 |
| 意向共享锁 IS | 表级 | 事务打算对某些行加 S 锁时先加 IS |
| 意向排他锁 IX | 表级 | 事务打算对某些行加 X 锁时先加 IX |
| 记录锁 Record Lock | 单条索引记录 | 总是锁**索引记录**，没有可用索引时锁隐藏聚簇索引 |
| 间隙锁 Gap Lock | 索引记录之间的间隙 | 阻止其他事务在间隙中插入；纯抑制性，S/X 间隙锁之间不冲突 |
| 临键锁 Next-Key Lock | 记录锁 + 记录前间隙 | RR 默认加锁单位，左开右闭区间 |
| 插入意向锁 Insert Intention Lock | 间隙内的插入位置 | 同一间隙内不同位置的插入互不阻塞，但与 gap lock 冲突 |
| 自增锁 AUTO-INC Lock | 表级（语句级） | 控制自增列分配，`innodb_autoinc_lock_mode` 可调 |
| 谓词锁 Predicate Lock | 空间索引 | 用于 `SPATIAL` 索引的并发控制 |

**意向锁兼容矩阵**（表级，`IX` 与 `IS` 互相兼容，`X`/`S` 表锁与所有冲突）：

| 当前持有 \ 请求 | IS | IX | S | X |
|---|---|---|---|---|
| IS | 兼容 | 兼容 | 兼容 | 冲突 |
| IX | 兼容 | 兼容 | 冲突 | 冲突 |
| S | 兼容 | 冲突 | 兼容 | 冲突 |
| X | 冲突 | 冲突 | 冲突 | 冲突 |

> 意向锁的意义：当某事务想对整张表加 S/X 锁时，不必逐行检查是否有行锁，只需看表上的意向锁即可。

**Next-Key Lock 区间示例**：若某索引当前值为 `10, 11, 13, 20`，则加锁区间为：

```text
(-∞, 10]   (10, 11]   (11, 13]   (13, 20]   (20, +∞)
```

其中 `+∞` 是 `supremum` 伪记录；`(20, +∞)` 对应纯间隙锁。例如 `SELECT * FROM t WHERE id = 13 FOR UPDATE` 在 RR 下通常锁 `(11, 13]`；`SELECT * FROM t WHERE id > 13 AND id < 20 FOR UPDATE` 会锁 `(13, 20)` 间隙，阻止插入 15。

**不同语句加锁规则速记（RR）**：

- 唯一索引 + 等值条件命中记录：退化为记录锁（只锁该行）；未命中则可能加间隙锁。
- 普通索引 / 非唯一条件：使用 next-key lock 锁记录及间隙，并可能回表锁主键记录。
- 范围查询：锁住扫描到的索引记录与间隙（可能多锁，如 `id > 10` 会锁到最后一个值之后）。
- `UPDATE`/`DELETE` 实际扫描到的行加 X 锁，未命中的行也可能被间隙锁住；**扫描范围越小，锁越少**，所以要为 `WHERE` 条件建合适索引。
- `INSERT`：对新插入记录加 X 记录锁；插入前检查间隙上是否有 gap lock/next-key lock，有则等待（插入意向锁）。

```sql
-- 查看当前锁与等待关系（8.0+ Performance Schema，替代旧的 information_schema.innodb_locks）
SELECT * FROM performance_schema.data_locks;
SELECT * FROM performance_schema.data_lock_waits;
SELECT * FROM performance_schema.metadata_locks;
```

### 6.6 死锁：原因、排查与规避

**死锁**：两个或多个事务互相持有对方需要的锁，形成循环等待。InnoDB 能自动检测死锁（`innodb_deadlock_detect`，默认 `ON`），发现后回滚其中一个事务，报错 `ERROR 1213 (40001): Deadlock found when trying to get lock`；未检测到死锁时由 `innodb_lock_wait_timeout`（默认 **50 秒**）超时回滚，报错 `1205`。

```sql
-- 会话 A                          -- 会话 B
START TRANSACTION;                 START TRANSACTION;
UPDATE shop.product_v2            UPDATE shop.product_v2
SET price = 1 WHERE id = 1;       SET price = 2 WHERE id = 2;
-- 此时 A 持有 id=1 的 X 锁        -- B 持有 id=2 的 X 锁
UPDATE shop.product_v2            UPDATE shop.product_v2
SET price = 3 WHERE id = 2;       SET price = 4 WHERE id = 1;  -- 互相等待 → 死锁
```

**排查手段**：

```sql
SHOW ENGINE INNODB STATUS\G      -- 查看 LATEST DETECTED DEADLOCK 段落
SELECT * FROM performance_schema.data_lock_waits;
SELECT * FROM performance_schema.data_locks;
SHOW VARIABLES LIKE 'innodb_deadlock_detect';
SHOW VARIABLES LIKE 'innodb_lock_wait_timeout';
```

**减少死锁的实践（官方 `innodb-deadlocks-handling.html`）**：

1. **统一加锁顺序**：多个事务按相同顺序（如按主键升序）访问表和行，是消除死锁最有效的方法。
2. **缩短事务、避免大事务**：事务内不要做网络调用/人工等待；大批量更新拆小批次提交。
3. **走索引缩小锁范围**：`UPDATE`/`DELETE` 的 `WHERE` 尽量用索引，避免全表扫描锁住所有记录与间隙；能用唯一索引等值条件最好。
4. **合理选择隔离级别**：RC 不加间隙锁，可显著减少间隙锁导致的死锁（需接受不可重复读）。
5. **一次锁定需要的行**：先 `SELECT ... FOR UPDATE` 再更新，避免多语句逐步升级锁。
6. **应用层重试**：捕获 1213/1205 后做有限次退避重试；对幂等操作友好设计。
7. **慎用 `LOCK TABLES` 与显式长事务**；`SKIP LOCKED` 可避免队列场景的争用。

### 6.7 自检清单

- [ ] 能说出 ACID 各自对应 InnoDB 的哪些机制（undo/redo/MVCC/锁）
- [ ] 能解释 RR 与 RC 在快照创建时机、间隙锁、binlog 格式上的差异
- [ ] 能画出 undo 版本链并说明 Read View 可见性判断的 4 条规则
- [ ] 能区分快照读与当前读，知道 `FOR UPDATE` / `FOR SHARE` / `NOWAIT` / `SKIP LOCKED`
- [ ] 能说出 S/X、IS/IX、记录锁、间隙锁、next-key lock、插入意向锁的区别
- [ ] 能复现一次死锁并通过 `SHOW ENGINE INNODB STATUS` 定位，给出至少 3 条规避措施

---

## 第 7 章 InnoDB 底层原理

> 本章对应官方手册第 17 章 *The InnoDB Storage Engine*。理解这一章，第 4~6 章的索引、事务、锁就不再是死记硬背。

### 7.1 InnoDB 整体架构

```text
                ┌─────────────────────────── InnoDB ───────────────────────────┐
    SQL 请求 ──▶ │  内存结构 (In-Memory)                 磁盘结构 (On-Disk)       │
                │  ┌─────────────────────┐            ┌──────────────────────┐  │
                │  │ Buffer Pool 缓冲池  │◀── 读/刷 ──▶│ 表空间 .ibd（页 16KB）│  │
                │  │  - 数据页 / 索引页   │            │  undo 表空间          │  │
                │  │  - 脏页 flush list   │            │  系统表空间           │  │
                │  │  - 改良 LRU 链       │            └──────────────────────┘  │
                │  ├─────────────────────┤            ┌──────────────────────┐  │
                │  │ Change Buffer 写缓冲 │── merge ──▶│ 二级索引页            │  │
                │  ├─────────────────────┤            ├──────────────────────┤  │
                │  │ Log Buffer 日志缓冲 │── 刷盘 ──▶ │ Redo Log #innodb_redo │  │
                │  └─────────────────────┘            ├──────────────────────┤  │
                │                                     │ Doublewrite Buffer   │  │
                │                                     ├──────────────────────┤  │
                │                                     │ Undo Logs 回滚段      │  │
                │                                     └──────────────────────┘  │
                └──────────────────────────────────────────────────────────────┘
   Server 层：Binary Log（binlog，归档/复制） 与 InnoDB Redo Log 通过两阶段提交保持一致
```

**官方术语对照**：

| 内存结构 | 作用 | 8.4 默认/要点 |
|---|---|---|
| Buffer Pool | 缓存表数据页与索引页，是 InnoDB 最重要的内存区域 | `innodb_buffer_pool_size` 默认 128 MB；专用服务器可分配至多约 80% 物理内存 |
| Change Buffer | 缓存对**不在缓冲池中的二级索引页**的写操作，等页被读入时再 merge | 8.4 默认 `innodb_change_buffering = none`（不再默认启用） |
| Adaptive Hash Index | 为热点索引页建立哈希索引加速等值查询 | 8.4 默认 `innodb_adaptive_hash_index = OFF` |
| Log Buffer | 暂存 redo log，事务提交/刷盘时写入 redo 文件 | 8.4 默认 `innodb_log_buffer_size = 64 MiB` |

| 磁盘结构 | 作用 |
|---|---|
| Tables / Tablespaces | 表数据与索引存放在表空间（默认每表一个 `.ibd` 文件，`innodb_file_per_table=ON`） |
| Pages | InnoDB 最小 I/O 单位，默认 `innodb_page_size = 16 KB`；索引页即 B+Tree 节点 |
| Doublewrite Buffer | 刷脏页前先把页写入 doublewrite 文件，防止页只写了一半导致数据损坏 |
| Redo Log | 物理日志，记录“对页做了什么修改”，用于崩溃恢复（WAL） |
| Undo Logs | 逻辑日志，记录修改前的旧版本，用于回滚与 MVCC 一致性读 |

### 7.2 Buffer Pool：InnoDB 的性能核心

- 读写都先经过 Buffer Pool：读页时若在内存中直接返回（逻辑读），不在则从磁盘读入（物理读）；修改页时直接改内存页并标记为**脏页**，由后台线程异步刷盘。
- **改良 LRU**：新读入的页不是插到链表头部，而是插入 `old sublist` 的头部（midpoint insertion）。默认 `old` 子表占 3/8；在 `old` 区停留超过 `innodb_old_blocks_time`（毫秒）后被再次访问，才晋升到 `new` 区。这样一次全表扫描带入的大量页不会把热数据全部挤出。
- **刷脏页**：后台 page cleaner 线程按 `innodb_io_capacity`（8.4 默认 10000）与 `innodb_io_capacity_max`（默认 2 倍）控制刷盘速率；`innodb_page_cleaners` 在 8.4 默认等于 `innodb_buffer_pool_instances`。
- 8.4 起 `innodb_buffer_pool_instances` 不再固定默认 8：缓冲池 ≤ 1 GiB 时为 1，> 1 GiB 时自动计算（1~64）；`innodb_buffer_pool_size` 需为 `chunk_size × instances` 的整数倍。
- 监控命中率：

```sql
SHOW VARIABLES LIKE 'innodb_buffer_pool_size';
SHOW VARIABLES LIKE 'innodb_buffer_pool_instances';
SHOW STATUS LIKE 'Innodb_buffer_pool_read_requests'; -- 逻辑读次数
SHOW STATUS LIKE 'Innodb_buffer_pool_reads';         -- 物理读次数
-- 命中率 ≈ (read_requests - reads) / read_requests
SELECT * FROM sys.innodb_buffer_stats_by_table ORDER BY pages DESC LIMIT 10;
```

> 经验：Buffer Pool 命中率长期低于 99% 时，优先排查是否有大表全表扫描、缺少索引，其次再考虑扩大 `innodb_buffer_pool_size`。扩大缓冲池对读多写少、数据集大于内存的实例收益最大。

### 7.3 Redo Log：WAL 与崩溃恢复

**核心思想 WAL（Write-Ahead Logging）**：修改数据页之前，先把修改记录顺序写入 redo log；只要 redo 落盘，即使脏页还没刷盘、实例突然宕机，重启时也能重放 redo 恢复数据。

**官方要点（`innodb-redo-log.html`）**：

- redo log 是**磁盘结构**，记录对表数据的修改请求；未完成的数据文件更新会在初始化阶段、接受连接之前自动重放。
- redo log 由多个文件组成，写入内容是 redo 记录，用递增的 **LSN** 标识；checkpoint 推进时最旧的 redo 会被截断/覆盖。
- 文件位于数据目录的 `#innodb_redo` 下（可用 `innodb_log_group_home_dir` 修改），命名 `#ib_redoN`，分为 ordinary（使用中）与 spare（备用，后缀 `_tmp`）两类；InnoDB 尽量维持 **32 个**文件，每个大小为 `innodb_redo_log_capacity / 32`。
- `innodb_redo_log_capacity` 控制 redo log 占用的磁盘空间，可在配置文件或运行时 `SET GLOBAL` 修改；若未设置它但设置了 `innodb_log_file_size` / `innodb_log_files_in_group`，容量按二者乘积计算。8.4 默认容量为 **100 MiB**（`104857600` 字节，可在 `SHOW STATUS LIKE 'Innodb_redo_log_capacity_resized'` 中核对）。
- checkpoint 时把 checkpoint LSN 写入对应 redo 文件头，恢复时从最新的 checkpoint LSN 开始重放。
- redo 先写入 **Log Buffer**，再由 `innodb_flush_log_at_trx_commit` 控制提交时如何刷盘：

| `innodb_flush_log_at_trx_commit` | 行为 | 持久性 | 性能 |
|---|---|---|---|
| `1`（默认） | 每次提交都写 log buffer 并 `fsync` 到磁盘 | 最安全，符合 ACID D | 每次提交一次 fsync，可合并组提交 |
| `2` | 每次提交写到 OS 缓存，不 `fsync`；每秒由后台刷盘 | 实例崩溃不丢，OS/断电可能丢 1 秒 | 较快 |
| `0` | 每秒由后台线程写并 `fsync` | 最多丢 1 秒事务 | 最快，但金融等场景不可用 |

```sql
SHOW VARIABLES LIKE 'innodb_flush_log_at_trx_commit';
SHOW VARIABLES LIKE 'innodb_redo_log_capacity';
SHOW VARIABLES LIKE 'innodb_log_buffer_size';
SHOW STATUS  LIKE 'Innodb_redo_log%';        -- checkpoint_lsn / current_lsn / capacity_resized 等
SELECT FILE_ID, START_LSN, END_LSN, SIZE_IN_BYTES, IS_FULL
FROM performance_schema.innodb_redo_log_files;
```

- redo log 满且无法推进 checkpoint 时，会触发更激进的刷脏页（“日志追尾”），表现为写入抖动、TPS 下降；适当增大 `innodb_redo_log_capacity` 可吸收写入峰值。
- 8.4 中 `innodb_io_capacity=10000`、`innodb_io_capacity_max=2*innodb_io_capacity`、`innodb_log_buffer_size=64MiB`，均比 8.0 更偏向现代 SSD 环境。
- **不要在生产环境禁用 redo log**：`ALTER INSTANCE DISABLE INNODB REDO_LOG` 仅用于新实例批量导入数据，意外宕机会导致数据文件损坏且无法重启。

### 7.4 Undo Log 与 Purge

- undo 存放在 **undo 表空间**（undo tablespaces）的 rollback segment 中，记录被修改行的旧版本。
- **insert undo**：只用于回滚，事务提交后即可丢弃；**update undo**：除回滚外还要服务 MVCC 一致性读，必须等到没有事务需要它的快照时才能丢弃。
- 行被 `DELETE` 时不会立即物理删除，而是打上删除标记；只有对应的 update undo 被丢弃时，**purge 线程**才真正清理。长事务会阻止 purge 推进，导致 undo 膨胀、表空间不收缩（“表膨胀”），可用 `innodb_max_purge_lag` 控制滞后。
- 二级索引记录不含隐藏列，也不原地更新：更新二级索引列时会 delete-mark 旧记录并插入新记录；当二级索引记录被 delete-mark 或所在页被更新时，覆盖索引查询需要回聚簇索引取正确版本（见官方 `innodb-multi-versioning.html`）。
- 监控长事务（长事务是 undo 膨胀、锁等待、主从延迟的共同根因）：

```sql
SELECT trx_id, trx_state, trx_started, trx_mysql_thread_id, trx_query
FROM information_schema.INNODB_TRX
ORDER BY trx_started
LIMIT 10;
```

### 7.5 Doublewrite Buffer：防止页损坏

- 刷脏页时，InnoDB 先把页写入 **doublewrite buffer**（doublewrite 文件），再写到表空间中的正确位置。如果写页过程中发生操作系统/存储/进程异常，崩溃恢复时可以从 doublewrite 中找到完整副本修复半写页。
- doublewrite 以大块**顺序写**并一次 `fsync`，因此不是两倍 I/O 开销；`innodb_doublewrite` 默认开启（`ON` / `DETECT_AND_RECOVER`），`DETECT_ONLY` 只写元数据用于检测半写页。
- 8.4 默认 `innodb_doublewrite_files = 2`、`innodb_doublewrite_pages = 128`；doublewrite 文件位于数据目录，命名形如 `#ib_16384_0.dblwr`。
- 只有在对数据完整性要求低于性能（如压测）时才考虑关闭；生产库不建议关闭。

### 7.6 Binlog 与两阶段提交（2PC）

**binlog 与 redo log 的区别**：

| 维度 | Redo Log | Binary Log |
|---|---|---|
| 所属层 | InnoDB 存储引擎层 | Server 层 |
| 性质 | 物理日志：记录对页的修改 | 逻辑日志：记录数据变更语句或行镜像 |
| 写入方式 | 循环写，checkpoint 后覆盖 | 追加写，文件写满后切换新文件，归档保留 |
| 主要用途 | 崩溃恢复（WAL） | 主从复制、时间点恢复（PITR）、审计 |
| 关键参数 | `innodb_flush_log_at_trx_commit` | `sync_binlog`（默认 1）、`binlog_format`（8.4 默认 `ROW`）、`binlog_expire_logs_seconds`（默认 30 天） |

**为什么需要两阶段提交**：一个事务提交时要同时保证 redo log（本机数据）和 binlog（复制/恢复依据）一致，否则崩溃后可能出现“本机有数据但从库没有”或“从库有数据但本机回滚”的不一致。InnoDB 用内部 XA 两阶段提交：

```text
① 执行事务，redo log 写入并进入 prepare 状态（redo prepare）
② 写 binlog 并刷盘（binlog 提交）
③ redo log 写入 commit 标记（redo commit），事务完成
```

崩溃恢复时的判定规则：

- redo 处于 **prepare** 且 binlog 完整 → 提交事务；
- redo 处于 **prepare** 且 binlog 不完整 → 回滚事务；
- redo 已有 commit → 直接提交。

> 这也是“双 1 配置”（`innodb_flush_log_at_trx_commit=1` 且 `sync_binlog=1`）能保证主库崩溃不丢事务、主从数据一致的原因。

### 7.7 一条 UPDATE 的完整生命周期

以 `UPDATE product SET price = 459 WHERE id = 1`（id 为主键）为例：

```text
1. 连接器认证 → 解析器解析 → 优化器选择主键索引点查（type=const）
2. 执行器调用 InnoDB：通过聚簇索引定位 id=1 的记录所在页
3. 若页不在 Buffer Pool：从 .ibd 读入（必要时触发预读）
4. 当前读并加 X 记录锁；生成 undo log（旧版本 price=399 写入 undo 表空间）
5. 更新内存页中的记录：price=459，DB_TRX_ID=当前事务 ID，DB_ROLL_PTR 指向 undo
6. 修改写入 redo log（先写 Log Buffer）
7. 提交：redo prepare → 写 binlog → redo commit（两阶段提交）
8. 内存页变成脏页，后台 page cleaner 在合适时机刷盘；刷盘前先写 doublewrite
9. 若该行还有二级索引列被修改：对应二级索引旧记录 delete-mark，插入新记录
10. 一致性读通过 undo 版本链还原旧值，直到没有事务需要该版本，purge 清理 undo
```

### 7.8 8.4 默认参数变化速查（相对 8.0）

| 参数 | 8.4 默认值/行为 | 说明 |
|---|---|---|
| `innodb_buffer_pool_instances` | ≤1 GiB 为 1，>1 GiB 自动计算 1~64 | 不再固定 8 |
| `innodb_change_buffering` | `none` | 默认关闭 change buffer |
| `innodb_adaptive_hash_index` | `OFF` | 默认关闭自适应哈希 |
| `innodb_doublewrite_files` / `_pages` | `2` / `128` | 双写文件与每线程最大页数 |
| `innodb_flush_method` | Linux 上支持时 `O_DIRECT` | 避免双重缓存 |
| `innodb_io_capacity` / `_max` | `10000` / `2 × io_capacity` | 面向 SSD |
| `innodb_log_buffer_size` | `64 MiB` | redo 日志缓冲 |
| `innodb_numa_interleave` | `ON` | NUMA 交错分配内存 |
| `innodb_page_cleaners` | 等于 `innodb_buffer_pool_instances` | 刷脏页线程数 |
| `innodb_parallel_read_threads` | `CPU/8`，最小 4 | 并行读线程 |
| `innodb_purge_threads` | ≤16 核为 1，否则 4 | purge 线程 |
| `innodb_read_io_threads` | `CPU/2`，最小 4 | 读 I/O 线程 |
| `innodb_use_fdatasync` | `ON` | 用 `fdatasync` 替代 `fsync` |
| `temptable_max_ram` | 内存的 3%，限制在 1~4 GiB | 临时表引擎 |
| `temptable_max_mmap` / `temptable_use_mmap` | `0` / `OFF` | 临时表不使用 mmap |
| `mysql_native_password` | 默认不启用 | 需 `--mysql-native-password=ON` 显式开启 |
| `default_authentication_plugin` | 已移除 | 改用 `authentication_policy` |

> 参考：官方 1.4 节 *What Is New in MySQL 8.4 since MySQL 8.0*（<https://dev.mysql.com/doc/refman/8.4/en/mysql-nutshell.html>）。升级到 8.4 前务必核对这些默认值对现有 `my.cnf` 的影响。

### 7.9 自检清单

- [ ] 能画出 InnoDB 内存结构与磁盘结构，并说出各组件作用
- [ ] 能解释 Buffer Pool 的改良 LRU（midpoint insertion）如何防止全表扫描污染缓存
- [ ] 能说清 WAL 与 `innodb_flush_log_at_trx_commit` 三种取值的取舍
- [ ] 能解释 redo log、undo log、binlog 三者的区别与各自用途
- [ ] 能说明两阶段提交的三个步骤及崩溃恢复判定规则
- [ ] 能复述一条 UPDATE 从执行到提交、刷盘的完整流程
- [ ] 知道 8.4 相对 8.0 至少 5 个重要默认参数变化

---

## 第 8 章 高可用、备份与运维

### 8.1 备份与恢复

**备份分类**：

| 维度 | 逻辑备份 | 物理备份 |
|---|---|---|
| 工具 | `mysqldump`、`mysqlpump`、`mysqlsh` dump utilities、`SELECT ... INTO OUTFILE` | 直接复制数据目录/表空间文件；Percona XtraBackup、MySQL Enterprise Backup；`CLONE` 插件（MySQL Shell / `CLONE INSTANCE`） |
| 内容 | SQL 语句（建表 + 插入） | `.ibd` 等物理文件 + redo/undo |
| 优点 | 跨版本、可读、可只备份部分表 | 速度快、适合大数据量、支持增量 |
| 缺点 | 大数据量慢、恢复慢（要重新执行 SQL） | 版本/平台相关、需要专用工具或停机 |
| 场景 | 小库、单表、逻辑迁移 | 生产大库全量/增量备份、快速恢复 |

**`mysqldump` 常用示例**：

```powershell
# 备份单个库（一致性快照，不锁表，适合 InnoDB；同时记录 binlog 位点）
# 注意用 --result-file 输出，避免 PowerShell 的 > 重定向生成 UTF-16 文件
mysqldump -u root -p --single-transaction --source-data=2 --routines --triggers --events --set-gtid-purged=OFF --result-file=shop_20261221.sql shop

# 备份所有库
mysqldump -u root -p --all-databases --single-transaction --source-data=2 --result-file=all_20261221.sql

# 恢复
mysql -u root -p shop < shop_20261221.sql
```

- `--single-transaction`：对 InnoDB 使用一致性快照，备份期间不阻塞写入（RR 下 `START TRANSACTION WITH CONSISTENT SNAPSHOT` 原理）；MyISAM 等非事务表不适用。
- `--source-data=2`（旧版 `--master-data`）：把备份对应的 binlog 文件与位点以注释形式写入 dump，用于后续 PITR 或搭建从库；`--set-gtid-purged` 默认值为 `AUTO`（GTID 开启时在 dump 中写入 `SET @@GLOBAL.gtid_purged`），GTID 环境下搭建从库用 `ON`/`AUTO`，仅在确认目标库 GTID 状态时用 `OFF`。
- `--routines --triggers --events`：默认不导出存储过程/函数/触发器/事件，需要显式指定。
- 恢复时若已有同名库，需先 `DROP DATABASE` 或手工清理；`--add-drop-table` 默认开启。
- **Windows 提示**：官方文档特别指出，在 PowerShell 中用 `>` 重定向生成的 dump 是 UTF-16 编码，无法正确导入，应改用 `--result-file=shop_20261221.sql` 输出（上面的命令在 PowerShell 中执行时建议换成 `--result-file`）。
- `--single-transaction` 期间不要对备份中的表执行 `ALTER/CREATE/DROP/RENAME/TRUNCATE TABLE` 等 DDL，否则一致读可能拿到错误内容或失败。

**时间点恢复（PITR）思路**：

```text
全量备份（记录 binlog 位点）
   + binlog 增量重放（从备份位点开始到误操作前）
   = 恢复到任意时间点
```

```powershell
# 1. 恢复全量备份
mysql -u root -p shop < shop_20261221.sql

# 2. 用 mysqlbinlog 导出备份位点之后的 binlog，再执行到误操作之前
mysqlbinlog --start-position=154 --stop-datetime="2026-12-21 10:00:00" --result-file=recover.sql mysql-bin.000012
mysql -u root -p shop < recover.sql
```

> 备份的核心是**定期演练恢复**：没验证过恢复的备份等于没有备份。建议开启 `binlog_expire_logs_seconds`（默认 30 天）确保有足够的 binlog 窗口，并把备份放到异机/对象存储。

### 8.2 主从复制

**复制原理（异步复制默认）**：

```text
   Source 主库                         Replica 从库
┌─────────────────┐            ┌────────────────────────────────────┐
│ 事务提交         │            │ I/O 线程(receiver)                  │
│  → 写 binlog     │── binlog ─▶│  → 写入 relay log                  │
│                 │  网络传输   │  → SQL 线程 / 并行 worker 重放      │
└─────────────────┘            │  → 写入从库数据文件                  │
                               └────────────────────────────────────┘
```

- **术语**：MySQL 8.0.26 起官方用 **source / replica** 替代 master / slave；命令同步改名：`CHANGE REPLICATION SOURCE TO`、`START REPLICA`、`STOP REPLICA`、`SHOW REPLICA STATUS`、`RESET REPLICA`；8.4 已**移除**旧的 `CHANGE MASTER TO` 等语法。
- **binlog 格式**：8.4 默认 `binlog_format = ROW`，推荐保持 ROW（复制最安全，避免 `NOW()`/`UUID()` 等不确定函数导致主从不一致）。8.4 中基于 writeset 的事务依赖追踪仅支持 row-based 日志，此时 `binlog_format` 必须为 `ROW`，`MIXED` 不再支持（官方 1.4 节说明）。
- **GTID**：全局事务 ID（`server_uuid:transaction_id`），用 `SOURCE_AUTO_POSITION = 1` 自动定位，不再手工计算 binlog 位点，主从切换更简单。

**主库配置（`my.cnf`）**：

```ini
[mysqld]
server-id = 1
log-bin = mysql-bin
binlog_format = ROW
sync_binlog = 1
gtid_mode = ON
enforce_gtid_consistency = ON
binlog_expire_logs_seconds = 604800   # 7 天
```

**从库配置**：

```ini
[mysqld]
server-id = 2
relay_log = relay-bin
gtid_mode = ON
enforce_gtid_consistency = ON
read_only = ON                        # 普通用户只读；管理员仍可写
replica_parallel_workers = 4          # 并行回放 worker 数（8.4 默认即为 4，多线程回放默认开启）
# 8.4 中 replica_parallel_type 默认 LOGICAL_CLOCK 且已标记为 deprecated；
# replica_preserve_commit_order 默认 ON，保证从库按主库顺序提交
```

**主库创建复制账号并导出快照**：

```sql
CREATE USER 'repl'@'%' IDENTIFIED BY 'Repl@2026!';
GRANT REPLICATION SLAVE ON *.* TO 'repl'@'%';
-- 8.4 中复制权限名仍为 REPLICATION SLAVE（与官方文档一致）
SHOW BINARY LOG STATUS;   -- 8.4 中替代 SHOW MASTER STATUS，查看当前 binlog 文件与位点
```

```powershell
# 建议用 --result-file 而非 > 重定向（PowerShell 重定向会产生 UTF-16 文件）
mysqldump -u root -p --all-databases --single-transaction --source-data=2 --routines --triggers --events --set-gtid-purged=ON --result-file=full.sql
# 在从库导入
mysql -u root -p < full.sql
```

**在从库建立复制（GTID 方式，8.4 语法）**：

```sql
CHANGE REPLICATION SOURCE TO
  SOURCE_HOST = '192.168.1.10',
  SOURCE_PORT = 3306,
  SOURCE_USER = 'repl',
  SOURCE_PASSWORD = 'Repl@2026!',
  SOURCE_AUTO_POSITION = 1,
  GET_SOURCE_PUBLIC_KEY = 1;      -- 非 TLS 连接且用 caching_sha2_password 时需要

START REPLICA;
SHOW REPLICA STATUS\G
```

关注 `SHOW REPLICA STATUS` 中的关键字段：

| 字段 | 含义 |
|---|---|
| `Replica_IO_Running` / `Replica_SQL_Running` | 必须都为 `Yes` |
| `Seconds_Behind_Source` | 主从延迟秒数（估算值） |
| `Last_IO_Error` / `Last_SQL_Error` | 复制报错原因 |
| `Source_Log_File` / `Read_Source_Log_Pos` | 当前读取位点 |
| `Retrieved_Gtid_Set` / `Executed_Gtid_Set` | GTID 接收与执行集合 |
| `Auto_Position` | 是否为 GTID 自动定位 |

**主从延迟的常见原因与优化**：

- **大事务**：一次更新百万行、大表 `DELETE`/`ALTER`，从库只能等事务执行完才提交；拆成小批次。
- **无主键/无索引表**：ROW 复制时从库按全表扫描应用每一行变更，极慢；所有表必须有主键。
- **从库并行度不足**：8.4 从库默认已开启多线程回放（`replica_parallel_workers=4`、`replica_parallel_type=LOGICAL_CLOCK`、`replica_preserve_commit_order=ON`），可按 CPU 适当调大 worker 数；主库在 ROW 格式下始终基于 writeset 生成事务依赖信息，以提升从库并行度。
- **从库硬件/配置弱于主库**：保证 buffer pool、IO 能力匹配；只读从库可关闭 binlog（`skip-log-bin`）以减少写入。
- **长事务/锁等待**：从库上的慢查询或备份阻塞回放；`read_only=ON` 防止误写。
- **监控**：`SHOW REPLICA STATUS`、`performance_schema.replication_applier_status_by_worker`、`mysql.replication_applier_status`。

**高可用方案（了解层次）**：

| 方案 | 特点 |
|---|---|
| 异步复制 + 半同步复制（`rpl_semi_sync_source` / `rpl_semi_sync_replica` 插件） | 半同步至少一个从库确认收到 binlog 才返回提交，降低丢事务风险 |
| MySQL Group Replication（MGR） | 基于 Paxos 的多副本一致性协议，自动选主，单主/多主模式 |
| MySQL InnoDB Cluster + MySQL Shell / Router | MGR + Router 自动路由读写、故障切换，官方推荐的企业级高可用方案 |
| 云托管 RDS / PolarDB 等 | 云厂商托管主从与自动故障切换 |

### 8.3 分区表

分区把一张大表在**逻辑上仍是一张表**，物理上拆成多个分区文件，查询时通过**分区裁剪（partition pruning）**只扫描相关分区。

```sql
-- RANGE 分区：按订单年份归档（注意：分区键必须包含在每个唯一键/主键中）
CREATE TABLE orders_range (
  id         BIGINT UNSIGNED NOT NULL,
  order_no   VARCHAR(32)     NOT NULL,
  amount     DECIMAL(12,2)   NOT NULL,
  created_at DATETIME        NOT NULL,
  PRIMARY KEY (id, created_at),
  UNIQUE KEY uk_order_no (order_no, created_at)
) ENGINE=InnoDB
PARTITION BY RANGE (YEAR(created_at)) (
  PARTITION p2024 VALUES LESS THAN (2025),
  PARTITION p2025 VALUES LESS THAN (2026),
  PARTITION p2026 VALUES LESS THAN (2027),
  PARTITION pmax  VALUES LESS THAN MAXVALUE
);

-- RANGE COLUMNS：直接按日期列分区，支持多列
CREATE TABLE orders_rc (
  id         BIGINT UNSIGNED NOT NULL,
  created_at DATETIME        NOT NULL,
  amount     DECIMAL(12,2)   NOT NULL,
  PRIMARY KEY (id, created_at)
) ENGINE=InnoDB
PARTITION BY RANGE COLUMNS (created_at) (
  PARTITION p2025 VALUES LESS THAN ('2026-01-01'),
  PARTITION p2026 VALUES LESS THAN ('2027-01-01'),
  PARTITION pmax  VALUES LESS THAN (MAXVALUE)
);

-- HASH / KEY 分区：均匀打散
CREATE TABLE logs_hash (
  id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  msg     VARCHAR(255),
  PRIMARY KEY (id, user_id)
) ENGINE=InnoDB
PARTITION BY HASH (user_id) PARTITIONS 8;

-- LIST 分区：按枚举值划分
CREATE TABLE orders_list (
  id     BIGINT UNSIGNED NOT NULL,
  region TINYINT NOT NULL,
  PRIMARY KEY (id, region)
) ENGINE=InnoDB
PARTITION BY LIST (region) (
  PARTITION p_north VALUES IN (1, 2, 3),
  PARTITION p_south VALUES IN (4, 5, 6)
);
```

```sql
-- 查看分区与裁剪效果
SELECT TABLE_NAME, PARTITION_NAME, TABLE_ROWS
FROM information_schema.PARTITIONS
WHERE TABLE_SCHEMA = 'shop' AND TABLE_NAME = 'orders_range';

EXPLAIN SELECT * FROM orders_range
WHERE created_at >= '2026-03-01' AND created_at < '2026-04-01';
-- partitions 列只显示 p2026，说明发生分区裁剪
```

**分区要点与限制**：

- 分区类型：`RANGE`、`RANGE COLUMNS`、`LIST`、`LIST COLUMNS`、`HASH`、`KEY`，以及子分区（`SUBPARTITION`）；8.4 中分区表只支持 InnoDB 与 NDB 引擎。
- **分区键必须包含在表上每个唯一键（包括主键）中**，否则建表报错；因此主键通常改为 `(id, 分区列)`。
- 分区表**不支持外键**；分区列的数据类型/表达式需满足类型要求；`RANGE` 支持 `YEAR()`、`TO_DAYS()` 等有限函数，推荐用 `RANGE COLUMNS` 直接按列分区。
- 分区裁剪依赖 `WHERE` 条件直接作用于分区列：`WHERE YEAR(created_at) = 2026` 可能无法裁剪，应写成范围条件。
- 分区的收益主要是**运维**（按分区快速删除历史数据 `ALTER TABLE ... DROP PARTITION`、分区维护、冷热分离），并不自动让所有查询变快；跨分区查询可能更慢（需要扫描多个分区）。分库分表（ShardingSphere、Vitess 等）解决的是单机容量与写入瓶颈，与分区不是一回事。
- 分区维护语法：`ALTER TABLE orders_range ADD PARTITION (...)`、`DROP PARTITION p2024`、`REORGANIZE PARTITION`、`EXCHANGE PARTITION ... WITH TABLE`。

### 8.4 用户、权限与安全

```sql
-- 创建用户（8.4 默认认证插件为 caching_sha2_password）
CREATE USER 'app'@'10.0.0.%' IDENTIFIED BY 'App@Strong#2026';

-- 最小权限授权：只给业务库的 DML
GRANT SELECT, INSERT, UPDATE, DELETE ON shop.* TO 'app'@'10.0.0.%';

-- 只读账号
CREATE USER 'readonly'@'%' IDENTIFIED BY 'Read@Strong#2026';
GRANT SELECT, SHOW VIEW ON shop.* TO 'readonly'@'%';

-- 角色（8.0+）：批量管理权限
CREATE ROLE 'app_rw';
GRANT SELECT, INSERT, UPDATE, DELETE ON shop.* TO 'app_rw';
GRANT 'app_rw' TO 'app'@'10.0.0.%';
SET DEFAULT ROLE 'app_rw' TO 'app'@'10.0.0.%';

-- 查看与回收权限
SHOW GRANTS FOR 'app'@'10.0.0.%';
REVOKE DELETE ON shop.* FROM 'app'@'10.0.0.%';
FLUSH PRIVILEGES;  -- 一般 GRANT/REVOKE 后不需要手动执行

-- 修改密码 / 锁定账户
ALTER USER 'app'@'10.0.0.%' IDENTIFIED BY 'NewPass@2026';
ALTER USER 'app'@'10.0.0.%' ACCOUNT LOCK;
```

**安全实践清单**：

- **8.4 认证变化**：`mysql_native_password` 默认不启用；旧应用若仍用该插件，应尽快升级驱动（Connector/J 8.x 支持 `caching_sha2_password`），或临时通过 `mysql_native_password=ON` 开启并规划迁移。
- 应用账号**禁止使用 root**，按“最小权限”授权，读写账号与只读账号分离；不同微服务使用独立账号。
- 绑定地址：`bind-address = 127.0.0.1` 或内网地址，不暴露 3306 到公网；启用 TLS（8.0+ 默认自动生成证书，`require_secure_transport=ON` 可强制加密）。
- 防 SQL 注入：应用层使用**参数化查询/预编译语句**，禁止字符串拼接 SQL；ORM 的 `${}` 拼接要审查。
- `sql_safe_updates = 1`：在 `mysql` 客户端中防止不带 `WHERE`/键条件的 `UPDATE`/`DELETE`；`local_infile` 默认关闭，不要随意开启。
- 开启审计与慢日志；定期检查 `mysql.user` 中的匿名账号、空密码账号、`%` 主机通配账号；`validate_password` 组件可强制密码复杂度。
- 备份文件加密存储；敏感字段（手机号、身份证等）应用层加密或脱敏。

### 8.5 参数调优速查

> 原则：**先定位瓶颈（CPU / 内存 / 磁盘 I/O / 锁 / 网络），再调参数**；一次只改一个变量并观察效果。多数“数据库慢”其实是 SQL 与索引问题，而不是参数问题。

| 参数 | 作用 | 建议 |
|---|---|---|
| `innodb_buffer_pool_size` | 缓存数据与索引页 | 专用服务器设为物理内存的 60%~80%，留足给 OS 与其他进程；需为 `chunk_size × instances` 整数倍 |
| `innodb_buffer_pool_instances` | 缓冲池实例数 | 8.4 默认自动推导（≤1 GiB 为 1），一般无需手动设置 |
| `innodb_redo_log_capacity` | redo log 总容量 | 8.4 默认 100 MiB 偏小；写入量大的库可设为数 GiB（如 4~16 GiB）以吸收写峰值 |
| `innodb_flush_log_at_trx_commit` | redo 刷盘策略 | 金融/强一致用 `1`；允许宕机丢 1 秒数据的业务可评估 `2` |
| `sync_binlog` | binlog 刷盘策略 | 默认 `1`，主从一致性要求高时保持 1（“双 1”） |
| `innodb_io_capacity` / `_max` | 后台刷脏页的 IO 速率 | 8.4 默认 10000 / 2 倍；NVMe 可适当调高 |
| `innodb_log_buffer_size` | redo 日志缓冲 | 8.4 默认 64 MiB，一般够用 |
| `max_connections` | 最大连接数 | 结合连接池评估，过大会耗尽内存；关注 `Threads_connected` / `Max_used_connections` |
| `tmp_table_size` / `max_heap_table_size` | 内存临时表上限 | 出现大量磁盘临时表（`Created_tmp_disk_tables`）且内存充足时可调大，注意是会话级上限 |
| `sort_buffer_size` / `join_buffer_size` | 每连接排序/连接缓冲 | **每连接分配**，不要盲目调大；优先通过索引消除 filesort 与 join buffer |
| `table_open_cache` | 打开表的缓存 | 表数量多时关注 `Opened_tables` 增长与 `Table_open_cache_hits` |
| `transaction_isolation` | 隔离级别 | 默认 `REPEATABLE READ`；互联网高并发可评估 `READ COMMITTED`（需确认业务与 binlog 格式） |
| `long_query_time` / `slow_query_log` | 慢查询阈值与开关 | 生产建议开启，阈值 0.5~1 秒 |
| `performance_schema` | 性能监控 | 8.4 默认开启，内存开销约数百 MB，建议保持开启用于诊断 |

```sql
-- 查看当前关键参数
SHOW VARIABLES WHERE Variable_name IN (
  'innodb_buffer_pool_size','innodb_redo_log_capacity','innodb_flush_log_at_trx_commit',
  'sync_binlog','max_connections','transaction_isolation','binlog_format','gtid_mode'
);

-- 查看连接与状态
SHOW STATUS LIKE 'Threads_connected';
SHOW STATUS LIKE 'Max_used_connections';
SHOW GLOBAL STATUS LIKE 'Innodb_buffer_pool_read%';
SHOW GLOBAL STATUS LIKE 'Created_tmp%tables';
```

### 8.6 线上故障排查清单

| 现象 | 优先排查 | 常用命令 |
|---|---|---|
| CPU 飙升 | 慢 SQL、全表扫描、并发高、排序/哈希 | `SHOW FULL PROCESSLIST`、`sys.statement_analysis`、慢日志 |
| 内存高 / OOM | Buffer Pool 过大、连接数过多、临时表/排序缓冲 | `SHOW VARIABLES`、`sys.memory_global_total` |
| 磁盘 I/O 高 | 缺索引、大范围扫描、刷脏页、日志追尾 | `EXPLAIN`、`Innodb_buffer_pool_reads`、`Innodb_redo_log%` |
| 写入卡顿 | 锁等待、长事务、redo 容量不足、大事务提交 | `data_lock_waits`、`INNODB_TRX`、`SHOW ENGINE INNODB STATUS` |
| 连接打满 | 连接泄漏、慢 SQL 占连接、连接池配置 | `Threads_connected`、`SHOW PROCESSLIST` |
| 主从延迟 | 大事务、无主键表、并行度、从库负载 | `SHOW REPLICA STATUS`、`replication_applier_status_by_worker` |
| 磁盘空间涨 | binlog 未清理、undo 膨胀（长事务）、碎片、general log | `SHOW BINARY LOGS`、`information_schema.TABLES`、`INNODB_TRX` |
| 死锁报错 | 加锁顺序、扫描范围、间隙锁 | `SHOW ENGINE INNODB STATUS`、`innodb_print_all_deadlocks=ON` |

```sql
-- 常用诊断 SQL 合集
-- 1. 当前会话与正在执行的 SQL
SELECT id, user, host, db, command, time, state, info
FROM information_schema.PROCESSLIST
WHERE command <> 'Sleep'
ORDER BY time DESC;

-- 2. 按总耗时排序的 SQL 摘要（Performance Schema）
SELECT digest_text, count_star, avg_timer_wait/1e9 AS avg_ms, sum_rows_examined
FROM performance_schema.events_statements_summary_by_digest
ORDER BY sum_timer_wait DESC
LIMIT 10;

-- 3. sys 库：语句/表/索引/锁等待分析
SELECT * FROM sys.statement_analysis LIMIT 10;
SELECT * FROM sys.statements_with_full_table_scans LIMIT 10;
SELECT * FROM sys.innodb_lock_waits;
SELECT * FROM sys.schema_unused_indexes;
SELECT * FROM sys.schema_redundant_indexes;

-- 4. 表空间与碎片
SELECT table_schema, table_name, table_rows,
       ROUND(data_length/1024/1024, 2) AS data_mb,
       ROUND(index_length/1024/1024, 2) AS index_mb,
       ROUND(data_free/1024/1024, 2) AS free_mb
FROM information_schema.TABLES
WHERE table_schema = 'shop'
ORDER BY data_length DESC
LIMIT 10;

-- 5. 元数据锁等待（DDL 被长查询阻塞）
SELECT * FROM performance_schema.metadata_locks;
```

### 8.7 自检清单

- [ ] 能用 `mysqldump --single-transaction --source-data=2` 完成全量备份并描述 PITR 流程
- [ ] 能用 8.4 新语法 `CHANGE REPLICATION SOURCE TO` 搭建基于 GTID 的主从复制
- [ ] 能读懂 `SHOW REPLICA STATUS` 的关键字段并列出至少 4 个延迟原因
- [ ] 能写出 `RANGE COLUMNS` 分区表并知道分区键与主键/唯一键的关系
- [ ] 能按最小权限原则创建账号、角色并说明 8.4 认证插件变化
- [ ] 能说出至少 8 个关键参数的作用与调优原则
- [ ] 面对 CPU、I/O、锁、连接打满、主从延迟等故障有清晰的排查路径

---

## 第 9 章 实战练习与面试高频问答

### 9.1 综合实战：电商订单库（可整套执行）

把前面各章的知识串起来：建库建表 → 造数据 → 写业务查询 → 建索引 → 看执行计划 → 事务演示。

```sql
DROP DATABASE IF EXISTS lab_mall;
CREATE DATABASE lab_mall DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE lab_mall;

CREATE TABLE customer (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name       VARCHAR(50)     NOT NULL,
  phone      VARCHAR(20)     NOT NULL,
  city       VARCHAR(50)     NOT NULL DEFAULT '',
  created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_phone (phone),
  KEY idx_city (city)
) ENGINE=InnoDB COMMENT='客户';

CREATE TABLE orders (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  customer_id BIGINT UNSIGNED NOT NULL,
  order_no    VARCHAR(32)     NOT NULL,
  amount      DECIMAL(12,2)   NOT NULL,
  status      TINYINT         NOT NULL DEFAULT 0 COMMENT '0待支付 1已支付 2已取消 3已退款',
  paid_at     DATETIME        NULL,
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_customer_created (customer_id, created_at),
  KEY idx_status_paid (status, paid_at)
) ENGINE=InnoDB COMMENT='订单';

CREATE TABLE order_item (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  order_id   BIGINT UNSIGNED NOT NULL,
  sku        VARCHAR(32)     NOT NULL,
  price      DECIMAL(10,2)   NOT NULL,
  quantity   INT UNSIGNED    NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  KEY idx_order (order_id)
) ENGINE=InnoDB COMMENT='订单明细';
```

**造一批测试数据**（用递归 CTE 快速生成 10 万客户、50 万订单，体验递归 CTE 的实用价值）：

```sql
SET SESSION cte_max_recursion_depth = 600000;  -- 默认 1000，超过会报错

INSERT INTO customer (name, phone, city)
WITH RECURSIVE seq (n) AS (
  SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 100000
)
SELECT CONCAT('客户', n),
       CONCAT('138', LPAD(n, 8, '0')),
       ELT(1 + (n % 5), '北京', '上海', '广州', '深圳', '杭州')
FROM seq;

INSERT INTO orders (customer_id, order_no, amount, status, paid_at, created_at)
WITH RECURSIVE seq (n) AS (
  SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 500000
)
SELECT 1 + (n % 100000),
       CONCAT('NO', LPAD(n, 12, '0')),
       ROUND(10 + (n % 10000) / 7, 2),
       n % 4,
       IF(n % 4 IN (1, 3), DATE_SUB(NOW(), INTERVAL (n % 365) DAY), NULL),
       DATE_SUB(NOW(), INTERVAL (n % 365) DAY)
FROM seq;

ANALYZE TABLE customer, orders;
```

**练习 1：最近 30 天已支付订单数与金额**

```sql
SELECT COUNT(*) AS order_cnt, SUM(amount) AS total_amount
FROM orders
WHERE status = 1
  AND paid_at >= DATE_SUB(NOW(), INTERVAL 30 DAY);
-- 命中 idx_status_paid (status, paid_at)
```

**练习 2：每个城市消费金额 Top 3 的客户（窗口函数）**

```sql
WITH city_rank AS (
  SELECT c.city, c.name, SUM(o.amount) AS total,
         ROW_NUMBER() OVER (PARTITION BY c.city ORDER BY SUM(o.amount) DESC) AS rn
  FROM orders o
  JOIN customer c ON c.id = o.customer_id
  WHERE o.status = 1
  GROUP BY c.city, c.id, c.name
)
SELECT city, name, total
FROM city_rank
WHERE rn <= 3
ORDER BY city, total DESC;
```

**练习 3：找出从未下单的客户（反连接）**

```sql
SELECT c.id, c.name
FROM customer c
LEFT JOIN orders o ON o.customer_id = c.id
WHERE o.id IS NULL
LIMIT 100;
```

**练习 4：按自然月统计 GMV，并计算环比（`LAG`）**

```sql
WITH monthly AS (
  SELECT DATE_FORMAT(created_at, '%Y-%m') AS ym, SUM(amount) AS gmv
  FROM orders
  WHERE status = 1
  GROUP BY ym
)
SELECT ym, gmv,
       LAG(gmv) OVER (ORDER BY ym) AS prev_gmv,
       ROUND((gmv - LAG(gmv) OVER (ORDER BY ym)) / LAG(gmv) OVER (ORDER BY ym) * 100, 2) AS mom_pct
FROM monthly
ORDER BY ym;
```

**练习 5：改写慢 SQL 并验证**

```sql
-- 原始写法：对 paid_at 套函数，索引失效
EXPLAIN SELECT COUNT(*) FROM orders WHERE DATE(paid_at) = DATE(NOW());
-- 改写为范围条件
EXPLAIN SELECT COUNT(*) FROM orders
WHERE paid_at >= CURDATE() AND paid_at < CURDATE() + INTERVAL 1 DAY;

-- 深分页优化：延迟关联
EXPLAIN SELECT o.* FROM orders o
JOIN (SELECT id FROM orders WHERE status = 1 ORDER BY id LIMIT 100000, 10) t ON o.id = t.id;
```

**练习 6：在一个会话里观察锁（可选）**

```sql
-- 会话 A
START TRANSACTION;
SELECT * FROM orders WHERE id = 1 FOR UPDATE;
-- 会话 B（会阻塞）
UPDATE orders SET status = 2 WHERE id = 1;
-- 会话 A 中查看
SELECT ENGINE, OBJECT_NAME, INDEX_NAME, LOCK_TYPE, LOCK_MODE, LOCK_DATA
FROM performance_schema.data_locks;
COMMIT;
```

### 9.2 面试高频 20 问（速答版）

| # | 问题 | 回答要点 |
|---|---|---|
| 1 | MySQL 一条查询的执行流程？ | 连接器 → 解析器 → 优化器（选索引/改写）→ 执行器 → 调用 InnoDB 引擎接口取行；Server 层负责 SQL 逻辑，存储引擎负责数据读写。 |
| 2 | 为什么 MySQL 索引用 B+Tree 而不是 B-Tree/哈希/红黑树？ | B+Tree 非叶子只存键，扇出大、树高矮（3 层千万级）；叶子有序且用链表相连，天然适合范围查询和排序；哈希不支持范围/排序；二叉树/红黑树层高太高，磁盘 I/O 次数多。 |
| 3 | 聚簇索引与二级索引的区别？ | 聚簇索引叶子存整行，每表一个（主键，或第一个非空唯一索引，否则隐藏 `GEN_CLUST_INDEX`）；二级索引叶子存索引列 + 主键值，需回表。 |
| 4 | 什么是覆盖索引？ | 查询所需列全部能从二级索引取得，无需回表；`EXPLAIN` 的 `Extra` 显示 `Using index`。 |
| 5 | 什么是最左前缀原则？ | 联合索引 `(a,b,c)` 按 a→b→c 排序，只能从最左列连续匹配；跳过 a 的条件无法用于定位（可能触发 skip scan）。 |
| 6 | 为什么建议用自增主键？ | 顺序插入减少页分裂和碎片；主键值会复制到每个二级索引，越短索引越小；随机 UUID 导致写放大和随机 I/O。 |
| 7 | 索引失效有哪些常见原因？ | 列上函数/运算、隐式类型转换、字符集/排序规则不一致、前导 `%` 模糊、`OR` 连接非索引列、不满足最左前缀、范围列后的列无法定位、优化器估算全表更快。 |
| 8 | `Using index`、`Using index condition`、`Using where` 区别？ | 依次为：覆盖索引无需回表；ICP 在引擎层用索引过滤（回表前）；Server 层对引擎返回的行再过滤（通常是回表后）。 |
| 9 | `COUNT(*)`、`COUNT(1)`、`COUNT(列)` 区别？ | `COUNT(*)` 与 `COUNT(1)` 统计所有行（InnoDB 会选最小的二级索引扫描）；`COUNT(列)` 只统计该列非 NULL 的行。 |
| 10 | RR 与 RC 的区别？ | RR 默认：首次一致读建快照并复用、用间隙锁/next-key lock 防幻读、支持 statement binlog；RC 每次一致读新建快照、基本不加间隙锁、只支持 row binlog、并发更高但可能不可重复读。 |
| 11 | MVCC 如何实现？ | 隐藏列 `DB_TRX_ID`/`DB_ROLL_PTR` + undo 版本链 + Read View；按 `creator_trx_id`、`min_trx_id`、`max_trx_id`、`m_ids` 判断版本可见性，不可见则沿版本链回溯。 |
| 12 | 快照读与当前读的区别？ | 普通 `SELECT` 是快照读，读 Read View 对应版本、不加锁；`FOR UPDATE`/`FOR SHARE`、`UPDATE`/`DELETE`/`INSERT` 是当前读，读最新版本并加锁。 |
| 13 | 间隙锁与 next-key lock 是什么？ | 间隙锁锁记录之间的间隙，阻止插入，纯抑制性（S/X 间隙锁不冲突）；next-key lock = 记录锁 + 记录前间隙，左开右闭，是 RR 默认加锁单位；RC 下基本不用间隙锁。 |
| 14 | 死锁如何产生、如何避免？ | 循环等待；InnoDB 自动检测并回滚代价小的事务（1213）。避免：统一加锁顺序、缩短事务、走索引缩小锁范围、一次锁完需要的行、必要时降为 RC、应用层重试。 |
| 15 | redo log、undo log、binlog 的区别？ | redo：InnoDB 物理日志，WAL 崩溃恢复；undo：逻辑日志，回滚 + MVCC；binlog：Server 层逻辑日志，复制与 PITR。 |
| 16 | 什么是两阶段提交？ | redo prepare → 写 binlog → redo commit；保证 redo 与 binlog 一致，崩溃后依据 redo 状态和 binlog 完整性决定提交或回滚。 |
| 17 | 如何优化深分页 `LIMIT 100000,10`？ | 延迟关联（子查询先用覆盖索引取主键再回表）；或游标分页 `WHERE id > last_id ORDER BY id LIMIT 10`；或业务限制最大页数。 |
| 18 | 慢 SQL 排查思路？ | 慢日志/`EXPLAIN`/`EXPLAIN ANALYZE` 定位 → 看 `type/key/rows/Extra` → 索引问题（缺索引、失效、选错）→ SQL 改写（子查询、排序、分页）→ 统计信息 `ANALYZE TABLE` → 必要时架构优化（缓存、分库分表）。 |
| 19 | 主从复制的原理与延迟原因？ | 主库写 binlog → 从库 I/O 线程拉取写 relay log → SQL 线程（或并行 worker）重放。延迟原因：大事务、大表 DDL、从库单线程/并行度不足、从库硬件差、无主键表 row 复制慢、长事务导致锁等待。 |
| 20 | `TRUNCATE`、`DELETE`、`DROP` 区别？ | `DELETE` DML 逐行删除可回滚、不重置自增；`TRUNCATE` DDL 清空表、重置自增、不可回滚、速度快；`DROP` 删除表结构和数据。 |

### 9.3 进一步学习建议

- 在本地 MySQL 8.4 上用 `performance_schema`、`sys` 库观察真实指标，比只看文档更有效。
- 读官方手册时按“章节 → 子页面”顺序读：第 10 章 Optimization、第 17 章 InnoDB、第 19 章 Replication。
- 关注 MySQL 8.4 LTS 与 9.x 创新版的差异；生产环境优先选择 LTS 版本。
- 结合 Java 后端：学习 JDBC 参数化查询（防 SQL 注入）、连接池（HikariCP）配置、`@Transactional` 传播行为与数据库隔离级别的对应关系。

---

## 第 10 章 官方文档索引

以下链接均指向 **MySQL 8.4 Reference Manual**（<https://dev.mysql.com/doc/refman/8.4/en/>），按学习顺序排列，建议配合本指南逐章查阅原文。

| 主题 | 官方页面 |
|---|---|
| 8.4 新特性与默认值变化 | <https://dev.mysql.com/doc/refman/8.4/en/mysql-nutshell.html> |
| 官方 Tutorial（安装、连接、建表、查询） | <https://dev.mysql.com/doc/refman/8.4/en/tutorial.html> |
| 数据类型 | <https://dev.mysql.com/doc/refman/8.4/en/data-types.html> |
| 函数与运算符 | <https://dev.mysql.com/doc/refman/8.4/en/functions.html> |
| SQL 语句总览 | <https://dev.mysql.com/doc/refman/8.4/en/sql-statements.html> |
| JOIN 语法 | <https://dev.mysql.com/doc/refman/8.4/en/join.html> |
| 子查询优化 | <https://dev.mysql.com/doc/refman/8.4/en/subquery-optimization.html> |
| CTE（WITH） | <https://dev.mysql.com/doc/refman/8.4/en/with.html> |
| 窗口函数 | <https://dev.mysql.com/doc/refman/8.4/en/window-functions.html> |
| 视图 | <https://dev.mysql.com/doc/refman/8.4/en/views.html> |
| 存储对象（存储过程/函数/触发器） | <https://dev.mysql.com/doc/refman/8.4/en/stored-objects.html> |
| 优化总览 | <https://dev.mysql.com/doc/refman/8.4/en/optimization.html> |
| 索引使用 | <https://dev.mysql.com/doc/refman/8.4/en/mysql-indexes.html> |
| 多列索引 | <https://dev.mysql.com/doc/refman/8.4/en/multiple-column-indexes.html> |
| EXPLAIN 输出格式 | <https://dev.mysql.com/doc/refman/8.4/en/explain-output.html> |
| EXPLAIN ANALYZE | <https://dev.mysql.com/doc/refman/8.4/en/explain.html> |
| 聚簇索引与二级索引 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-index-types.html> |
| InnoDB 索引物理结构 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-physical-structure.html> |
| InnoDB 架构 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-architecture.html> |
| Buffer Pool | <https://dev.mysql.com/doc/refman/8.4/en/innodb-buffer-pool.html> |
| Redo Log | <https://dev.mysql.com/doc/refman/8.4/en/innodb-redo-log.html> |
| Undo Logs | <https://dev.mysql.com/doc/refman/8.4/en/innodb-undo-logs.html> |
| Doublewrite Buffer | <https://dev.mysql.com/doc/refman/8.4/en/innodb-doublewrite-buffer.html> |
| ACID 模型 | <https://dev.mysql.com/doc/refman/8.4/en/mysql-acid.html> |
| 多版本并发控制 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-multi-versioning.html> |
| InnoDB 锁 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-locking.html> |
| 事务隔离级别 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html> |
| 一致性非锁定读 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-consistent-read.html> |
| 锁定读 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html> |
| 不同语句设置的锁 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-locks-set.html> |
| 死锁处理 | <https://dev.mysql.com/doc/refman/8.4/en/innodb-deadlocks-handling.html> |
| 备份与恢复 | <https://dev.mysql.com/doc/refman/8.4/en/backup-and-recovery.html> |
| mysqldump | <https://dev.mysql.com/doc/refman/8.4/en/mysqldump.html> |
| 主从复制 | <https://dev.mysql.com/doc/refman/8.4/en/replication.html> |
| 复制配置 | <https://dev.mysql.com/doc/refman/8.4/en/replication-configuration.html> |
| 分区 | <https://dev.mysql.com/doc/refman/8.4/en/partitioning.html> |
| 权限与账户管理 | <https://dev.mysql.com/doc/refman/8.4/en/privileges-provided.html> |
| Performance Schema | <https://dev.mysql.com/doc/refman/8.4/en/performance-schema.html> |
| sys Schema | <https://dev.mysql.com/doc/refman/8.4/en/sys-schema.html> |
| Workbench Visual Explain 教程 | <https://dev.mysql.com/doc/workbench/en/wb-tutorial-visual-explain-dbt3.html> |

> 文档编写说明：本指南内容基于 MySQL 8.4 官方参考手册整理，示例 SQL 在 MySQL 8.4 语法下编写；不同小版本或 9.x 创新版可能存在差异，以官方最新文档为准。

