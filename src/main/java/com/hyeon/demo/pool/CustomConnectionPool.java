package com.hyeon.demo.pool;

import java.util.HashSet;
import java.util.Set;

/**
 * 제한된 크기의 가상 커넥션 풀(Connection Pool)을 나타내는 클래스입니다.
 * 자원이 누수될 때 발생하는 풀 고갈(Exhaustion) 장애 상태를 재현하는 데 사용됩니다.
 */
public class CustomConnectionPool {
    private final int maxActive;
    private final Set<Connection> activeConnections = new HashSet<>();
    private int connectionCounter = 0;

    public CustomConnectionPool(int maxActive) {
        this.maxActive = maxActive;
    }

    /**
     * 풀에서 가용한 커넥션을 가져옵니다.
     * 최대 활성 커넥션 개수를 초과하면 커넥션 풀 고갈 예외를 던집니다.
     */
    public synchronized Connection getConnection() {
        if (activeConnections.size() >= maxActive) {
            throw new RuntimeException("❌ [Error] 커넥션 풀 고갈! 허용된 최대 커넥션 개수(" + maxActive + ")를 초과했습니다.");
        }
        
        connectionCounter++;
        Connection connection = new Connection(String.valueOf(connectionCounter), this);
        activeConnections.add(connection);
        return connection;
    }

    /**
     * 커넥션을 사용 완료한 뒤 풀에 반환합니다.
     */
    public synchronized void releaseConnection(Connection connection) {
        activeConnections.remove(connection);
    }

    public synchronized int getActiveCount() {
        return activeConnections.size();
    }

    public synchronized void reset() {
        activeConnections.clear();
        connectionCounter = 0;
        System.out.println("🔄 [Pool] 커넥션 풀이 강제 리셋되었습니다.");
    }
}
