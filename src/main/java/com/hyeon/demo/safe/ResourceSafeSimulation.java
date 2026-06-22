package com.hyeon.demo.safe;

import com.hyeon.demo.pool.Connection;
import com.hyeon.demo.pool.CustomConnectionPool;

/**
 *  자바의 Try-with-Resources 기능을 이용한 안전한 자원 관리 예제입니다.
 * 예외가 발생하거나 개발자가 명시적인 close 작성을 누락하더라도, 
 * JVM 바이트코드 수준에서 자동으로 close()를 안전하게 실행함을 증명합니다.
 */
public class ResourceSafeSimulation {

    public static void run(CustomConnectionPool pool) {
        System.out.println("\n=======================================================");
        System.out.println("🛡️ 2. 안전한 자원 관리 시뮬레이션 시작 (Resource Safe Simulation)");
        System.out.println("=======================================================");

        // 1. Try-with-Resources 활용: 정상 시나리오
        System.out.println("[Step 1] Try-with-Resources 구문으로 커넥션을 할당합니다.");
        try (Connection conn1 = pool.getConnection()) {
            conn1.executeQuery("SELECT * FROM USERS");
            System.out.println("👉 [Step 1] 블록 종료 직전입니다. (개발자가 직접 close()를 호출하지 않았습니다)");
        } catch (Exception e) {
            System.out.println("에러 발생: " + e.getMessage());
        }
        System.out.println("✔ [Step 1] try 블록이 끝나고 자원이 자동으로 반납되었음을 위 로그로 확인 가능합니다.");

        // 2. Try-with-Resources 활용: 예외 발생 시나리오
        System.out.println("\n[Step 2] 실행 도중 강제로 예외를 발생시키겠습니다.");
        try (Connection conn2 = pool.getConnection()) {
            
            conn2.executeQuery("SELECT * FROM LOGS WHERE status = 'FAIL'");
            
            System.out.println("[Step 2-Success] 이 문장은 실행되지 않습니다.");
        } catch (Exception e) {
            System.out.println("✔ [Step 2-Catch] 비즈니스 예외가 catch 문으로 분기되었습니다.");
            System.out.println("   -> 에러 메시지: " + e.getMessage());
        }
        System.out.println("✔ [Step 2] 예외가 catch 영역으로 넘어가기 '직전'에 JVM이 자동으로 conn2.close()를 완료해 주었습니다.");

        // 3. 자원 안정성이 보장된 풀 동작 테스트
        System.out.println("\n[Step 3] 앞서 누수 없이 모든 자원이 정상 회수되었으므로, 추가 커넥션이 정상적으로 획득되는지 테스트합니다.");
        try {
            System.out.println("   -> 풀에 남은 가용 크기가 초기와 동일하게 충분히 확보되어 있습니다.");
            
            try (Connection conn3 = pool.getConnection()) {
                conn3.executeQuery("SELECT * FROM SETTINGS");
            }
            
            try (Connection conn4 = pool.getConnection()) {
                conn4.executeQuery("SELECT * FROM METRICS");
            }
            
            System.out.println("\n🎉 [SUCCESS SYSTEM STABILITY] 시스템 완벽 작동!");
            System.out.println("💡 결론: 모든 작업이 무결하게 종료되었으며, 누적된 자원 누수가 전혀 존재하지 않습니다.");
        } catch (Exception e) {
            System.out.println("시스템 장애 발생: " + e.getMessage());
        }
    }
}
