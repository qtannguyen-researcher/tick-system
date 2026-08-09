# Phase 1 Requirements – Simulation Kernel Foundation

**Version:** 1.0
**Status:** Draft
**Language:** Java 21 (Pure Java)
**Framework:** None

---

# 1. Objective

Phase 1 xây dựng **Simulation Kernel** – nền tảng nhỏ nhất có thể chạy một vòng lặp Tick độc lập.

Sau khi hoàn thành Phase 1, engine **không mô phỏng bất kỳ domain nào** (Traffic, Physics, AI...).

Nó chỉ chịu trách nhiệm:

* quản lý lifecycle
* quản lý Tick
* quản lý Clock
* chạy Tick Loop
* quản lý Module
* phát Engine Events
* cung cấp Extension Point

Đây sẽ là nền móng cho tất cả các phase sau.

---

# 2. Scope

## Included

* Engine Lifecycle
* Tick
* Tick Loop
* Tick Clock
* Tick Rate
* Runner
* Configuration
* Logger
* Module
* Listener
* Engine Event

## Excluded

* ECS
* Entity
* Component
* World
* Physics
* AI
* Networking
* Database
* Event Bus
* Commands
* Parallel Execution
* Distributed Simulation

---

# 3. Architecture Goal

```text
                 +----------------------+
                 | SimulationRunner     |
                 +----------+-----------+
                            |
                            v
                 +----------------------+
                 | SimulationEngine     |
                 +----------+-----------+
                            |
          +-----------------+-----------------+
          |                 |                 |
          v                 v                 v
      TickLoop         TickClock         ModuleManager
          |
          v
      TickListener
```

---

# 4. Milestone Breakdown

---

# Milestone 1 — Hello Simulation

## Objective

Tạo executable đầu tiên.

Engine chưa có lifecycle.

Chỉ cần chạy được.

---

## Deliverables

```
simulation/
    Main.java
    Simulation.java
```

---

## Functional Requirements

Simulation phải có

```
start()
```

---

## Output

```
Hello Simulation
```

---

## Acceptance Criteria

* project compile
* program chạy
* exit normally

---

# Milestone 2 — Engine Lifecycle

## Objective

Bổ sung vòng đời của engine.

---

## Deliverables

```
EngineState.java
SimulationEngine.java
```

---

## Engine State

```
CREATED

↓

INITIALIZED

↓

RUNNING

↓

STOPPED
```

---

## Functional Requirements

Simulation phải hỗ trợ

```
initialize()

start()

stop()
```

---

## Rules

Không được:

```
RUNNING

↓

INITIALIZED
```

Không được:

```
STOPPED

↓

RUNNING
```

---

## Acceptance Criteria

Lifecycle chuyển đúng trạng thái.

---

# Milestone 3 — Tick

## Objective

Định nghĩa Tick.

---

## Deliverables

```
Tick.java
```

---

## Tick

Chỉ gồm

```
tickNumber
```

Ví dụ

```
1

2

3

4
```

---

## Functional Requirements

Engine phải tạo Tick tăng liên tục.

---

## Acceptance Criteria

Tick luôn tăng.

Không được giảm.

---

# Milestone 4 — Tick Loop

## Objective

Xây Tick Loop.

---

## Deliverables

```
TickLoop.java
```

---

## Flow

```
while(running)

↓

nextTick()
```

---

## Acceptance Criteria

Engine chạy Tick liên tục.

---

# Milestone 5 — Tick Rate

## Objective

Giới thiệu Tick Rate.

---

## Deliverables

```
TickRate.java
```

---

## Supported

Ví dụ

```
20 TPS

30 TPS

60 TPS
```

---

## Rules

Tick phải cách nhau đúng khoảng thời gian cấu hình (trong giới hạn sai số của hệ điều hành và JVM).

---

## Acceptance Criteria

Tick rate có thể thay đổi.

---

# Milestone 6 — Simulation Clock

## Objective

Đưa khái niệm thời gian vào engine.

---

## Deliverables

```
SimulationClock.java
```

---

## Tick

```
Tick #

Simulation Time
```

Ví dụ

```
Tick 5

250 ms
```

---

## Rules

Simulation Time

không phụ thuộc

```
System.currentTimeMillis()
```

Engine phải sử dụng thời gian mô phỏng (simulation time) được tính từ Tick và Tick Rate.

---

## Acceptance Criteria

Simulation Time luôn tăng.

---

# Milestone 7 — Stop Condition

## Objective

Engine biết khi nào dừng.

---

## Deliverables

```
StopCondition.java
```

---

## Example

```
Run 100 Tick

↓

Stop
```

---

## Acceptance Criteria

Engine dừng đúng Tick.

---

# Milestone 8 — Pause / Resume

## Objective

Hỗ trợ pause.

---

## State

```
RUNNING

↓

PAUSED

↓

RUNNING
```

---

## Requirements

Pause

không reset Tick.

Resume

tiếp tục Tick kế tiếp.

---

## Acceptance Criteria

Tick Number không mất.

---

# Milestone 9 — Configuration

## Objective

Đưa toàn bộ magic number ra ngoài.

---

## Deliverables

```
SimulationConfig.java
```

---

## Config

```
Tick Rate

Max Tick

Verbose

Auto Start
```

---

## Acceptance Criteria

Không còn hardcode.

---

# Milestone 10 — Logger

## Objective

Chuẩn hóa logging.

---

## Deliverables

```
SimulationLogger.java
```

---

## Requirements

Không sử dụng

```
System.out.println()
```

trực tiếp trong engine.

---

## Acceptance Criteria

Toàn bộ log đi qua Logger.

---

# Milestone 11 — Engine Events

## Objective

Engine phát lifecycle event.

---

## Events

```
EngineInitialized

EngineStarted

TickStarted

TickFinished

EngineStopped
```

---

## Rules

Đây KHÔNG phải Event Bus.

---

## Acceptance Criteria

Listener nhận đúng event.

---

# Milestone 12 — Tick Listener

## Objective

Cho phép mở rộng Tick.

---

## Interface

```
beforeTick()

onTick()

afterTick()
```

---

## Rules

Engine gọi đúng thứ tự.

```
before

↓

on

↓

after
```

---

## Acceptance Criteria

Listener hoạt động.

---

# Milestone 13 — Module

## Objective

Module hóa engine.

---

## Deliverables

```
Module.java

ModuleManager.java
```

---

## Lifecycle

```
initialize()

shutdown()
```

---

## Rules

Module không biết nhau.

---

## Acceptance Criteria

Engine load nhiều Module.

---

# Milestone 14 — Runner

## Objective

Tách Runner.

---

## Deliverables

```
SimulationRunner.java
```

---

## Flow

```
Runner

↓

Engine

↓

Tick Loop
```

---

## Rules

Main không trực tiếp điều khiển Tick.

---

## Acceptance Criteria

Main chỉ khởi tạo Runner.

---

# Milestone 15 — Cleanup

## Objective

Ổn định Phase 1.

---

## Bao gồm

* package organization
* naming convention
* JavaDoc
* unit tests
* integration tests
* benchmark cơ bản
* code formatting
* dependency cleanup

---

## Acceptance Criteria

* 100% milestone trước hoạt động.
* Không có TODO blocker.
* Không có dependency không sử dụng.
* API công khai được tài liệu hóa.

---

# 5. Non-functional Requirements

## Performance

* Hỗ trợ tối thiểu 60 TPS ổn định trên môi trường phát triển.
* Tick Loop không tạo đối tượng không cần thiết trong mỗi vòng lặp.

## Threading

* Chỉ sử dụng **một luồng (single-threaded)**.
* Chưa hỗ trợ parallel execution.

## Dependencies

* Java 21
* JUnit 5
* SLF4J + Logback (hoặc Java System.Logger nếu muốn giảm phụ thuộc)

Không sử dụng:

* Spring Boot
* Jakarta EE
* CDI
* Guice
* Dagger

## Design Principles

* Framework-agnostic.
* Constructor Injection.
* Composition over Inheritance.
* SOLID.
* Low Coupling.
* High Cohesion.
* Public API tối thiểu.
* Không sử dụng reflection hoặc annotation để điều khiển logic engine.

---

# 6. Definition of Done

Phase 1 được coi là hoàn thành khi:

* Engine có lifecycle đầy đủ.
* Tick Loop hoạt động ổn định.
* Tick Rate có thể cấu hình.
* Simulation Clock độc lập với thời gian hệ thống.
* Có cơ chế Start, Stop, Pause và Resume.
* Có Module và Tick Listener làm điểm mở rộng.
* Có Logger và Engine Events cơ bản.
* Có bộ Unit Test và Integration Test xác nhận hành vi.
* Toàn bộ mã nguồn của `simulation-core` không phụ thuộc bất kỳ framework ứng dụng nào (Spring Boot, Jakarta EE, Quarkus...), tạo nền tảng để các phase tiếp theo chỉ tập trung vào các khái niệm mô phỏng như World, Entity, System và Agent.
