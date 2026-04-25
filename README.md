# 智绘课表 - 基于AI课程难度预测的大学智能排课系统

## 项目简介

智绘课表是一款基于AI课程难度预测的大学智能排课系统，通过预测课程冲突概率并生成优化的排课方案，帮助学生和教务管理人员更好地进行选课和排课决策。

## 技术栈

### 后端
- **框架**: Spring Boot 2.7.18
- **数据访问**: JPA + MyBatis-Plus
- **数据库**: H2 (开发环境) / MySQL (生产环境)
- **工具库**: Hutool, Lombok, Jackson

### 前端
- **框架**: Vue 3
- **UI组件库**: Element Plus
- **图表库**: ECharts
- **HTTP客户端**: Axios
- **路由**: Vue Router 4
- **样式**: SCSS

## 核心功能模块

### 1. 课程管理模块
- 课程信息的录入、编辑、删除和查询
- 支持按院系、学期、难度等条件筛选
- 课程难度自动预测和更新

### 2. 学生选课模块
- 学生意向课程的添加和移除
- 选课优先级设置
- 冲突风险实时分析

### 3. 排课算法模块
- **课程难度预测**: 基于课程类型、学分、学时、是否核心课程等因素预测难度等级（1-5级）
- **冲突概率预测**: 综合时间冲突、难度冲突、负荷冲突三个维度计算冲突概率
- **推荐算法**: 基于贪心算法生成最优排课方案，考虑学分限制、难度分布、负荷均衡等因素

### 4. 可视化课表模块
- 使用ECharts渲染交互式周课表
- 按颜色区分不同课程
- 支持悬停查看课程详情
- 课表统计信息展示

## 项目结构

```
zhinengpaikexitong/
├── backend/                          # 后端项目
│   ├── src/main/java/com/zhihuikebiao/
│   │   ├── controller/              # 控制器层
│   │   │   ├── CourseController.java
│   │   │   ├── CourseSelectionController.java
│   │   │   ├── ScheduleRecommendationController.java
│   │   │   ├── ScheduleVisualizationController.java
│   │   │   └── StudentController.java
│   │   ├── dto/                     # 数据传输对象
│   │   ├── entity/                  # 实体类
│   │   ├── repository/              # 数据访问层 (JPA Repository)
│   │   ├── service/                 # 业务逻辑层
│   │   │   ├── CourseDifficultyPredictionService.java
│   │   │   ├── ConflictPredictionService.java
│   │   │   ├── ScheduleRecommendationService.java
│   │   │   └── ...
│   │   └── ZhiHuiKeBiaoApplication.java
│   ├── src/main/resources/
│   │   └── application.yml
│   └── pom.xml
├── frontend/                         # 前端项目
│   ├── src/
│   │   ├── api/                      # API接口封装
│   │   ├── router/                   # 路由配置
│   │   ├── styles/                   # 样式文件
│   │   ├── views/                    # 页面组件
│   │   │   ├── Home.vue              # 首页
│   │   │   ├── Schedule.vue          # 可视化课表
│   │   │   ├── Selection.vue         # 选课管理
│   │   │   ├── Recommendation.vue    # 智能推荐
│   │   │   ├── Course.vue            # 课程管理
│   │   │   ├── ConflictAnalysis.vue  # 冲突分析
│   │   │   └── DifficultyAnalysis.vue # 难度分析
│   │   ├── App.vue
│   │   └── main.js
│   ├── package.json
│   └── vue.config.js
└── README.md
```

## 核心算法说明

### 课程难度预测算法
```
难度等级 = 基础难度 + 学分因子 + 学时因子 + 核心课程加成 + 先修课程加成

其中：
- 基础难度：根据课程类型确定（专业核心课5分，必修课4分等）
- 学分因子：学分/2
- 学时因子：学时/32/2
- 核心课程加成：1分
- 先修课程加成：最多2分

最终难度等级限定在1-5之间
```

### 冲突概率预测算法
```
总冲突概率 = 时间冲突分数 × 0.4 + 难度冲突分数 × 0.35 + 负荷冲突分数 × 0.25

各维度计算：
1. 时间冲突：检查课程时间安排是否重叠，计算重叠比例
2. 难度冲突：两门课程难度等级乘积/25，双高难度课程额外加成
3. 负荷冲突：总学分超过8学分后，风险递增
```

### 排课推荐算法
```
推荐评分 = 学分符合度 × 0.3 + 冲突避免度 × 0.35 + 难度适宜度 × 0.15 + 负荷均衡度 × 0.2

组合生成策略：
1. 生成所有满足学分范围（12-20学分）的课程组合
2. 过滤掉高难度课程超过2门的组合
3. 计算每个组合的推荐评分
4. 按评分降序排列，返回Top5推荐方案
```

## 安装与运行

### 环境要求
- JDK 1.8+
- Node.js 16+
- Maven 3.6+

### 后端启动
```bash
cd backend

# 使用Maven编译
mvn clean install

# 运行Spring Boot应用
mvn spring-boot:run

# 或直接运行jar包
java -jar target/zhihuikebiao-1.0.0.jar
```

后端服务启动后访问：
- 应用地址：http://localhost:8080
- H2控制台：http://localhost:8080/h2-console

### 前端启动
```bash
cd frontend

# 安装依赖
npm install

# 开发模式运行
npm run serve

# 生产构建
npm run build
```

前端服务启动后访问：http://localhost:8081

## API接口说明

### 课程管理
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/courses | 获取所有课程 |
| GET | /api/courses/{id} | 根据ID获取课程 |
| POST | /api/courses | 创建课程 |
| PUT | /api/courses/{id} | 更新课程 |
| DELETE | /api/courses/{id} | 删除课程 |
| GET | /api/courses/search | 搜索课程 |
| GET | /api/courses/semester/{semester} | 按学期查询课程 |

### 学生管理
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/students | 获取所有学生 |
| POST | /api/students | 创建学生 |
| PUT | /api/students/{id} | 更新学生 |
| DELETE | /api/students/{id} | 删除学生 |

### 选课管理
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/selections/student/{studentId} | 获取学生选课记录 |
| POST | /api/selections | 添加选课 |
| DELETE | /api/selections | 移除选课 |
| POST | /api/selections/update-conflicts | 更新冲突风险 |

### 排课推荐
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/recommendations/student/{studentId} | 生成排课推荐 |
| POST | /api/recommendations/save | 保存推荐方案 |

### 课表可视化
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/schedule/student/{studentId} | 获取学生课表 |
| GET | /api/schedule/demo | 获取演示课表 |

## 数据模型

### 主要实体
- **Course**: 课程信息，包含难度等级、作业负荷因子等
- **Student**: 学生信息
- **CourseSelection**: 选课记录，包含优先级、冲突风险评分等
- **CourseSchedule**: 课程时间安排
- **CourseConflict**: 课程冲突分析记录
- **ScheduleRecommendation**: 排课推荐方案

## 特性亮点

1. **智能难度预测**: 自动根据课程属性预测难度等级，无需人工标注
2. **多维度冲突分析**: 从时间、难度、负荷三个维度综合评估课程组合风险
3. **个性化推荐**: 根据学生选课意向生成最优排课方案
4. **可视化展示**: 使用ECharts实现美观的课表展示和数据分析图表
5. **前后端分离**: 清晰的REST API设计，易于扩展和维护

## 后续优化方向

- 引入机器学习模型优化难度预测准确率
- 添加学生历史成绩数据，实现个性化推荐
- 支持教务端批量排课功能
- 添加课程评价和反馈机制
- 支持多学期数据对比分析
