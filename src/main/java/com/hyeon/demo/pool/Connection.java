package com.hyeon.demo.pool;

/**
 * 외부 자원(DB 연결, 소켓, 파일 스트림 등)을 모방한 가상 커넥션 클래스입니다.
 * AutoCloseable을 구현하여 try-with-resources에 의해 자동 해제될 수 있도록 설계되었습니다.
 */
public class Connection implements AutoCloseable {
    private final String id;
    private final CustomConnectionPool pool;
    private boolean isClosed = false;

    public Connection(String id, CustomConnectionPool pool) {
        this.id = id;
        this.pool = pool;
        System.out.println("[Connection-" + id + "] 자원이 할당되었습니다. (풀 활성 커넥션 수: " + pool.getActiveCount() + ")");
    }

    /**
     * 비즈니스 로직을 수행하는 메서드입니다.
     * 특정 조건에서 예외(Exception)를 강제로 발생시켜 예외 상황에서의 자원 해제 여부를 테스트합니다.
     */
    public void executeQuery(String sql) {
        if (isClosed) {
            throw new IllegalStateException("[Connection-" + id + "] 에러: 이미 닫힌 커넥션에서 쿼리를 실행할 수 없습니다.");
        }
        System.out.println("[Connection-" + id + "] 쿼리 실행 중: " + sql);
        
        // 특정 예외 발생 시나리오 시뮬레이션
        if (sql.contains("FAIL")) {
            throw new RuntimeException("[Connection-" + id + "] 데이터베이스 조회 중 치명적인 예외가 발생했습니다!");
        }
    }

    @Override
    public void close() {
        if (!isClosed) {
            isClosed = true;
            pool.releaseConnection(this);
            System.out.println("[Connection-" + id + "] 자원이 안전하게 해제 및 반납되었습니다. (풀 활성 커넥션 수: " + pool.getActiveCount() + ")");
        } else {
            System.out.println("[Connection-" + id + "] 경고: 이미 반납된 자원입니다.");
        }
    }

    public String getId() {
        return id;
    }
}
