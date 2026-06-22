package com.hyeon.demo;

import com.hyeon.demo.leak.ResourceLeakSimulation;
import com.hyeon.demo.pool.CustomConnectionPool;
import com.hyeon.demo.safe.ResourceSafeSimulation;

/**
 * 자바 자원 해제(Try-with-Resources) 성능 및 안전성 검증 데모 어플리케이션의 진입점입니다.
 * 자원 누수가 발생하는 위험한 케이스와 Try-with-Resources를 적용하여 안전한 케이스의 
 * 차이를 직관적으로 실행하여 보여줍니다.
 */
public class AppMain {
    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("☕ Java Resource Lifecycle & Leakage Prevention Demo Application");
        System.out.println("==================================================================");

        // 1. 최대 활성 커넥션 개수가 3개인 한정된 리소스 풀 생성
        CustomConnectionPool pool = new CustomConnectionPool(3);

        // 2. 누수 발생 시뮬레이션 가동 (에러 및 고갈 발생)
        ResourceLeakSimulation.run(pool);

        // 3. 데모 검증을 위해 커넥션 풀 강제 클리어 및 상태 리셋
        System.out.println("\n");
        pool.reset();

        // 4. 안전한 자원 해제 시뮬레이션 가동 (동일 예외가 나더라도 무탈하게 재사용)
        ResourceSafeSimulation.run(pool);
        
        System.out.println("\n==================================================================");
        System.out.println("👋 데모 실행이 완료되었습니다. 자세한 분석은 README.md를 참조하세요.");
        System.out.println("==================================================================");
    }
}
