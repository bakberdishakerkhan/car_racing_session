# 🏎️ Car Racing Game

Полноценная настольная игра на Java с графическим интерфейсом (Swing).

## 📋 Требования

- **Java 17+** (протестировано на OpenJDK 21)
- **Maven 3.8+** (для сборки)
- **MySQL 8.x** (для БД — опционально, игра работает без неё)

## 🗄️ База данных (опционально)

```bash
# Создать схему
mysql -u root -p < database/schema.sql

# Настроить подключение в:
# src/main/java/com/carracing/utils/Constants.java
# Строки DB_URL, DB_USER, DB_PASSWORD
```

## 🔨 Сборка

```bash
# Если есть интернет и Maven Central доступен:
mvn clean package
java -jar target/CarRacingGame-1.0-SNAPSHOT-jar-with-dependencies.jar

# Без интернета (только javac):
javac --release 17 -cp mysql-connector-java-8.0.33.jar \
  -d target/classes $(find src -name "*.java")
java -cp target/classes:mysql-connector-java-8.0.33.jar com.carracing.Main
```

## 🎮 Управление

| Клавиша | Действие |
|---------|----------|
| `←` / `A` | Влево |
| `→` / `D` | Вправо |
| `↑` / `W` | Чуть вперёд |
| `↓` / `S` | Чуть назад |
| `P` / `Esc` | Пауза |
| `M` | Вкл/выкл звук |

## 🌐 Мультиплеер

1. Один игрок нажимает **Host Server** в меню — сервер стартует на порту 12345
2. Оба игрока играют и результаты отправляются на сервер
3. Таблица лидеров доступна через кнопку **Leaderboard**

## 📦 Структура пакетов

```
com.carracing/
├── Main.java              — точка входа
├── interfaces/            — Movable, Drawable
├── model/                 — Car, PlayerCar, EnemyCar, Obstacle, Bonus, GameResult
├── controller/            — GameController (game loop + threads), InputHandler
├── view/                  — Swing GUI: MainFrame, GamePanel, ...
├── network/               — GameServer (TCP), GameClient
├── database/              — DatabaseManager (JDBC), PlayerDAO
└── utils/                 — Constants, FileManager, SoundManager
```

## ✅ Покрытие требований

| Требование | Реализация |
|---|---|
| OOP 25% | `Car` → `PlayerCar`, `EnemyCar`; интерфейсы `Movable`, `Drawable`; полиморфизм `draw()` |
| Collections 5% | `ArrayList<EnemyCar/Obstacle/Bonus>` в `GameController` |
| Файлы 10% | `FileManager` — `scores.txt` через `java.nio.file` |
| Threads 10% | `game-loop-thread` (60 FPS) + `enemy-thread` (параллельное движение) |
| Sockets 15% | `GameServer` (multi-client TCP) + `GameClient` |
| JDBC+MySQL 15% | `DatabaseManager` singleton, `PlayerDAO` CRUD, триггер, view |
| GUI 20% | Swing CardLayout: меню, игра, game over, таблица лидеров |
