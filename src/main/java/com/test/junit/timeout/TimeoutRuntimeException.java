package com.test.junit.timeout;

import com.test.junit.anotation.TimeUnit;

public class TimeoutRuntimeException extends RuntimeException {

    private long expectedTime;
    private long actualTime;
    private TimeUnit timeUnit;

    public TimeoutRuntimeException(long expectedTime, long actualTime, TimeUnit timeUnit) {
        this.expectedTime = expectedTime;
        this.actualTime = actualTime;
        this.timeUnit = timeUnit;
    }

    public TimeoutRuntimeException(String message, long expectedTime, long actualTime, TimeUnit timeUnit) {
        super(message);
        this.expectedTime = expectedTime;
        this.actualTime = actualTime;
        this.timeUnit = timeUnit;
    }

    public TimeoutRuntimeException() {
    }

    public TimeoutRuntimeException(String message) {
        super(message);
    }

    public long getExpectedTime() {
        return expectedTime;
    }

    public long getActualTime() {
        return actualTime;
    }

    public TimeUnit getTimeUnit() {
        return timeUnit;
    }
}
