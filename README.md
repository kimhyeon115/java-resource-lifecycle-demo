# Java 외부 자원 누수 예방 및 자동 생명주기 관리 데모 (`java-resource-lifecycle-demo`)

이 프로젝트는 파일 스트림, 데이터베이스 커넥션, 소켓 등 Java의 **외부 리소스(External Resources)**를 사용할 때 빈번히 발생하는 **자원 누수(Resource Leak) 장애**의 원인을 실험적으로 재현하고, **Try-with-Resources(AutoCloseable)** 기법을 통해 시스템의 연속성과 안정성을 어떻게 극대화할 수 있는지 검증한 기술 데모 저장소입니다.

실무에서 데이터 파싱 및 수집 처리 중 자원 닫기를 누락하여 **커넥션 풀 고갈(Exhaustion) 및 전역 타임아웃 마비**가 발생했던 실 사례를 토대로 단순화하여 모의 구현했습니다.

---

## 💡 핵심 어필 포인트

* **OS 수준의 리소스 수명 주기 이해**: JVM 가비지 컬렉터(GC)가 수거해주지 않는 파일 디스크립터(FD), 네트워크 소켓, DB 세션 등의 네이티브 자원 닫기를 관리해야 하는 이유를 이해하고 있습니다.
* **컴파일러 수준의 예외 억제(Suppressed Exceptions) 제어**: Java 7의 Try-with-Resources가 내부 바이트코드 변환을 통해 `Throwable.addSuppressed()`를 호출하여 자원 해제 과정에서 생기는 예외 유실 문제를 어떻게 차단하는지 이해하고 있습니다.
* **Before / After 아키텍처 비교**: 수동 `try-catch-finally` 패턴과 `try-with-resources` 구조의 신뢰성과 가독성 차이를 코드로 명확히 표현했습니다.

---

## 🛠️ 시스템 구성도 및 주요 구현 사항

```mermaid
graph TD
    A[Client Request / Batch Exec] --> B(Custom Connection Pool)
    B -->|Allocate Connection| C[Connection Resource]
    C -->|Run SQL Query| D[Execute Service]
    D -->|If Runtime Exception occurs?| E{Resource Control Mode}
    
    E -->|1. Legacy / Unsafe Mode| F[Skip Close Logic]
    F -->|Resource Leak| G[Pool Exhaustion / System Frozen]
    
    E -->|2. Try-with-Resources| H[JVM Auto close]
    H -->|Safe Return| I[Recover Active Connection Pool]
    I -->|Keep Server Running| J[System Stable]
```

### 📂 프로젝트 주요 구성 파일

* [AppMain.java](file:///C:/MyWork/java-resource-lifecycle-demo/src/main/java/com/hyeon/demo/AppMain.java): 시뮬레이션을 가동하고 커넥션 풀 상태 변화를 추적하는 메인 컨트롤러.
* [CustomConnectionPool.java](file:///C:/MyWork/java-resource-lifecycle-demo/src/main/java/com/hyeon/demo/pool/CustomConnectionPool.java): 가용한 커넥션 수를 한정(최대 3개)하여 누수가 발생할 때 풀이 고갈되는 현상을 재현하는 클래스.
* [Connection.java](file:///C:/MyWork/java-resource-lifecycle-demo/src/main/java/com/hyeon/demo/pool/Connection.java): `AutoCloseable` 인터페이스를 구현하고 비즈니스 예외 발생 및 풀 자원 반납 로그를 명확히 출력하는 타깃 리소스 클래스.
* [ResourceLeakSimulation.java](file:///C:/MyWork/java-resource-lifecycle-demo/src/main/java/com/hyeon/demo/leak/ResourceLeakSimulation.java): 예외 발생 혹은 수동 해제 누락으로 풀을 고갈시켜 전체 시스템 장애를 야기하는 비안정 시나리오.
* [ResourceSafeSimulation.java](file:///C:/MyWork/java-resource-lifecycle-demo/src/main/java/com/hyeon/demo/safe/ResourceSafeSimulation.java): Try-with-Resources 문법을 적용하여 명시적으로 close를 하지 않거나 도중 예외가 나더라도 안전하게 자원을 회수하는 안정 시나리오.

---

## 🔬 시나리오 실행 비교 및 성과

| 비교 지표 | 🚨 1. 자원 누수 모드 (Legacy) | 🛡️ 2. 자동 자원 관리 모드 (Try-with-Resources) |
| :--- | :--- | :--- |
| **코드 스타일** | 수동 `close()` 호출 방식 (예외 시 누락 위험) | 컴파일러가 바이트코드에 자동 주입 (`AutoCloseable`) |
| **예외 발생 시 자원 반납 여부** | ❌ **반납 실패** (예외 이후 구문 실행 생략됨) |  **완벽 반납** (예외 블록이 닫히며 즉시 반납) |
| **최종 시스템 상태** | 💀 **장애 (Connection Pool Exhausted)** | 🎉 **정상 가동 (누적 누출 0%)** |
| **예외 추적 능력 (Debug)** | 하위 예외 발생 시 상위의 close 예외가 원래 에러를 덮어씀 | `addSuppressed()` 기능으로 본 에러와 close 에러 모두 유지 |

---

## 💻 실행 방법 및 데모 로그 결과

### 빌드 및 실행 방법
본 프로젝트는 추가 라이브러리 없이 순수 Java 17 이상 및 Maven 컴파일 환경에서 원클릭으로 동작합니다.

```bash
# 프로젝트 루트 경로로 이동 후 빌드
mvn clean package

# 애플리케이션 실행
mvn exec:java -Dexec.mainClass="com.hyeon.demo.AppMain"
```

### 📋 실제 실행 결과 로그

```text
==================================================================
☕ Java Resource Lifecycle & Leakage Prevention Demo Application
==================================================================

=======================================================
🚨 1. 자원 누수 시뮬레이션 시작 (Resource Leak Simulation)
=======================================================
[Step 1] 정상적으로 커넥션을 가져와 사용합니다.
[Connection-1] 자원이 할당되었습니다. (풀 활성 커넥션 수: 1)
[Connection-1] 쿼리 실행 중: SELECT * FROM USERS
⚠️ [Warning] conn1.close()를 실수로 생략했습니다.

[Step 2] 쿼리 실행 도중 강제로 예외를 발생시킵니다.
[Connection-2] 자원이 할당되었습니다. (풀 활성 커넥션 수: 2)
[Connection-2] 쿼리 실행 중: SELECT * FROM LOGS WHERE status = 'FAIL'
✔ [Step 2-Catch] 비즈니스 예외가 안전하게 catch 문으로 처리되었습니다.
   -> 에러 메시지: [Connection-2] 데이터베이스 조회 중 치명적인 예외가 발생했습니다!
⚠️ [Warning] catch 후 close() 처리가 이루어지지 않아 conn2 자원이 그대로 누수되었습니다.

[Step 3] 풀에서 지속적으로 추가 커넥션을 요청합니다.
   -> 현재 미반환 상태의 자원이 쌓여 풀 고갈 직전입니다.
[Connection-3] 자원이 할당되었습니다. (풀 활성 커넥션 수: 3)
[Connection-3] 쿼리 실행 중: SELECT * FROM SETTINGS

[Step 4] 4번째 커넥션 획득 시도 (풀 한도 초과)

🔥 [CRITICAL SYSTEM FAILURE] 장애 발생!
   -> 예외 유형: java.lang.RuntimeException
   -> 상세 에러: ❌ [Error] 커넥션 풀 고갈! 허용된 최대 커넥션 개수(3)를 초과했습니다.
💡 결론: 반납되지 않은 커넥션(1번, 2번) 누적으로 인해 후속 시스템이 완전히 마비되었습니다.


🔄 [Pool] 커넥션 풀이 강제 리셋되었습니다.


=======================================================
🛡️ 2. 안전한 자원 관리 시뮬레이션 시작 (Resource Safe Simulation)
=======================================================
[Step 1] Try-with-Resources 구문으로 커넥션을 할당합니다.
[Connection-1] 자원이 할당되었습니다. (풀 활성 커넥션 수: 1)
[Connection-1] 쿼리 실행 중: SELECT * FROM USERS
👉 [Step 1] 블록 종료 직전입니다. (개발자가 직접 close()를 호출하지 않았습니다)
[Connection-1] 자원이 안전하게 해제 및 반납되었습니다. (풀 활성 커넥션 수: 0)
✔ [Step 1] try 블록이 끝나고 자원이 자동으로 반납되었음을 위 로그로 확인 가능합니다.

[Step 2] 실행 도중 강제로 예외를 발생시킵겠습니다.
[Connection-2] 자원이 할당되었습니다. (풀 활성 커넥션 수: 1)
[Connection-2] 쿼리 실행 중: SELECT * FROM LOGS WHERE status = 'FAIL'
[Connection-2] 자원이 안전하게 해제 및 반납되었습니다. (풀 활성 커넥션 수: 0)
✔ [Step 2-Catch] 비즈니스 예외가 catch 문으로 분기되었습니다.
   -> 에러 메시지: [Connection-2] 데이터베이스 조회 중 치명적인 예외가 발생했습니다!
✔ [Step 2] 예외가 catch 영역으로 넘어가기 '직전'에 JVM이 자동으로 conn2.close()를 완료해 주었습니다.

[Step 3] 앞서 누수 없이 모든 자원이 정상 회수되었으므로, 추가 커넥션이 정상적으로 획득되는지 테스트합니다.
   -> 풀에 남은 가용 크기가 초기와 동일하게 충분히 확보되어 있습니다.
[Connection-3] 자원이 할당되었습니다. (풀 활성 커넥션 수: 1)
[Connection-3] 쿼리 실행 중: SELECT * FROM SETTINGS
[Connection-3] 자원이 안전하게 해제 및 반납되었습니다. (풀 활성 커넥션 수: 0)
[Connection-4] 자원이 할당되었습니다. (풀 활성 커넥션 수: 1)
[Connection-4] 쿼리 실행 중: SELECT * FROM METRICS
[Connection-4] 자원이 안전하게 해제 및 반납되었습니다. (풀 활성 커넥션 수: 0)

🎉 [SUCCESS SYSTEM STABILITY] 시스템 완벽 작동!
💡 결론: 모든 작업이 무결하게 종료되었으며, 누적된 자원 누수가 전혀 존재하지 않습니다.

==================================================================
👋 데모 실행이 완료되었습니다. 자세한 분석은 README.md를 참조하세요.
==================================================================
```

---

## 🔬 Try-with-Resources의 내부 원리 (Under the Hood)

컴파일 시, Java 컴파일러는 Try-with-Resources 블록을 우리가 기존에 사용하던 복잡한 `try-catch-finally` 형태의 바이트코드로 변환합니다. 이때 핵심은 **예외가 손실되지 않도록 보장하는 구조**에 있습니다.

```java
// 컴파일 시 실제 바이트코드에 생성되는 논리적 매직 (Throwable.addSuppressed)
try {
    // 비즈니스 로직 수행
} catch (Throwable primaryException) {
    try {
        resource.close();
    } catch (Throwable closingException) {
        // 비즈니스 로직 예외(primaryException)에 
        // 자원 닫기 예외(closingException)를 '억제된 예외'로 첨부하여
        // 본래 발생한 핵심 에러 정보가 무관하게 덮어써지는 참사를 완벽 차단
        primaryException.addSuppressed(closingException);
    }
    throw primaryException;
}
```

이 동작 방식을 숙지하고 있기에, 실무에서도 자원 해제 중 발생하는 2차 에러로 인해 로그 디버깅에 방해받지 않는 강력한 장애 대응 코드를 신뢰성 있게 작성할 수 있습니다.
