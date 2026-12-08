package com.itembay.shop.global.observability;

public final class QueryCountHolder {

    private static final ThreadLocal<Counter> QUERY_COUNTER = new ThreadLocal<>();

    private QueryCountHolder() {
    }

    public static void start() {
        QUERY_COUNTER.set(new Counter());
    }

    public static void increment() {
        Counter counter = QUERY_COUNTER.get();
        if (counter != null) {
            counter.count++;
        }
    }

    public static int getCount() {
        Counter counter = QUERY_COUNTER.get();
        return counter != null ? counter.count : 0;
    }

    public static void clear() {
        QUERY_COUNTER.remove();
    }

    private static final class Counter {
        private int count = 0;
    }
}
