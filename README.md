# Maple MC Tutorial

一个基于 NeoForge 的 Minecraft 模组开发教程项目，旨在帮助开发者快速上手模组开发。

## 📖 项目简介

本项目是一个完整的 Minecraft 模组开发示例。


## 🛠️ 开发环境要求

| 依赖 | 版本 |
|------|------|
| Java Development Kit | 25+ |
| IntelliJ IDEA / Eclipse | 最新版 |
| Gradle | 9.x (内置) |
| NeoForge | 26.1.2.71+ |

## 🚀 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/your-repo/Maple-MC-Tutorial.git
cd Maple-MC-Tutorial
```

### 2. 导入到 IDE

**IntelliJ IDEA:**
- 打开 `File > Open`，选择项目根目录
- 等待 Gradle 同步完成
- 运行 `gradlew genSources` 生成源代码

**Eclipse:**
- 运行 `gradlew eclipse` 生成 Eclipse 项目文件
- 导入生成的项目

### 3. 运行游戏

```bash
# 运行客户端
gradlew runClient

# 运行服务端
gradlew runServer
```

## 📝 许可证

本项目基于 MIT 许可证开源。详见 [LICENSE](LICENSE) 文件。
你可以使用本模组作为基础，进行自己的模组开发。
