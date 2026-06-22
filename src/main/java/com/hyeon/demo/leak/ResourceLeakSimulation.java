package com.hyeon.demo.leak;

import com.hyeon.demo.pool.Connection;
import com.hyeon.demo.pool.CustomConnectionPool;

/**
 * ❌ 자원 누수(Resource Leak)가 발생하는 전통적인/잘못된 자원 관리 예제입니다.
 * 비즈니스 로직 실행 도중 예외가 발생하거나 명시적인 close 처리가 누락되어
 * 커넥션 풀이 금방 고갈(Exhaustion)되어 마비되는 장애 상황을 재현합니다.
 */
public class ResourceLeakSimulation {
    
    public static void run(CustomConnectionPool pool) {
        System.out.println("\n=======================================================");
        System.out.println("🚨 1. 자원 누수 시뮬레이션 시작 (Resource Leak Simulation)");
        System.out.println("=======================================================");
        
        // 1. 정상 작업 수행 (자원 해제 누락 가정)
        try {
            System.out.println("[Step 1] 정상적으로 커넥션을 가져와 사용합니다.");
            Connection conn1 = pool.getConnection();
            conn1.executeQuery("SELECT * FROM USERS");
            // 실수로 close() 호출을 누락함!
            System.out.println("⚠️ [Warning] conn1.close()를 실수로 생략했습니다.");
        } catch (Exception e) {
            System.out.println("에러 발생: " + e.getMessage());
        }

        // 2. 비즈니스 로직 내부 예외 발생으로 인한 자원 닫기 실패
        try {
            System.out.println("\n[Step 2] 쿼리 실행 도중 강제로 예외를 발생시킵니다.");
            Connection conn2 = pool.getConnection();
            
            // 쿼리 실행 도중 RuntimeException이 던져집니다.
            conn2.executeQuery("SELECT * FROM LOGS WHERE status = 'FAIL'");
            
            // 예외 발생으로 인해 아래의 close() 코드는 절대 실행되지 않습니다.
            System.out.println("[Step 2-Success] 이 문장은 실행되지 않습니다.");
            conn2.close();
        } catch (Exception e) {
            System.out.println("✔ [Step 2-Catch] 비즈니스 예외가 안전하게 catch 문으로 처리되었습니다.");
            System.out.println("   -> 에러 메시지: " + e.getMessage());
            System.out.println("⚠️ [Warning] catch 후 close() 처리가 이루어지지 않아 conn2 자원이 그대로 누수되었습니다.");
        }

        // 3. 자원 누수로 인한 풀 고갈 발생 단계
        try {
            System.out.println("\n[Step 3] 풀에서 지속적으로 추가 커넥션을 요청합니다.");
            System.out.println("   -> 현재 미반환 상태의 자원이 쌓여 풀 고갈 직전입니다.");
            
            // 3번째 커넥션 획득 (최대 풀 크기 3개로 가정했을 때 마지막 허용 커넥션)
            Connection conn3 = pool.getConnection();
            conn3.executeQuery("SELECT * FROM SETTINGS");
            
            System.out.println("\n[Step 4] 4번째 커넥션 획득 시도 (풀 한도 초과)");
            // 4번째 커넥션을 요청하는 순간 풀의 제한(3개)을 초과하여 RuntimeException 발생
            Connection conn4 = pool.getConnection();
            conn4.executeQuery("SELECT * FROM METRICS");
            
        } catch (Exception e) {
            System.out.println("\n🔥 [CRITICAL SYSTEM FAILURE] 장애 발생!");
            System.out.println("   -> 예외 유형: " + e.getClass().getName());
            System.out.println("   -> 상세 에러: " + e.getMessage());
            System.out.println("💡 결론: 반납되지 않은 커넥션(1번, 2번) 누적으로 인해 후속 시스템이 완전히 마비되었습니다.");
        }
    }
}
