package com.defha.apklab.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pure performance helpers (v1.9): bounded cache + pagination + TTL. */
public final class PerfCache {
    private PerfCache() {}

    public static final int PAGE_SIZE = 60;
    public static final long INSTALLED_TTL_MS = 5 * 60 * 1000L;

    /** Bounded LRU map; eldest entry evicted beyond capacity. */
    public static final class Lru<V> {
        private final int capacity;
        private final LinkedHashMap<String, V> map;

        public Lru(final int capacity) {
            this.capacity = Math.max(1, capacity);
            this.map = new LinkedHashMap<String, V>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(
                        Map.Entry<String, V> eldest) {
                    return size() > Lru.this.capacity;
                }
            };
        }

        public synchronized V get(String key) { return map.get(key); }
        public synchronized void put(String key, V value) {
            if (key != null && value != null) map.put(key, value);
        }
        public synchronized boolean contains(String key) {
            return map.containsKey(key);
        }
        public synchronized int size() { return map.size(); }
        public synchronized void clear() { map.clear(); }
    }

    /** First {@code limit} items (pagination window), never null. */
    public static <T> List<T> page(List<T> all, int limit) {
        List<T> out = new ArrayList<T>();
        if (all == null) return out;
        int n = Math.min(Math.max(0, limit), all.size());
        for (int i = 0; i < n; i++) out.add(all.get(i));
        return out;
    }

    public static boolean hasMore(int total, int shown) {
        return shown < total;
    }

    /** Rescan only when never loaded or TTL expired. */
    public static boolean shouldRescan(long loadedAtMs, long nowMs,
                                       long ttlMs) {
        if (loadedAtMs <= 0) return true;
        return nowMs - loadedAtMs >= ttlMs;
    }

    /** Cheap change signature to skip identical list rebuilds. */
    public static String signature(List<String> parts) {
        StringBuilder sb = new StringBuilder();
        if (parts != null) {
            for (String p : parts) sb.append(p).append('|');
        }
        return sb.toString();
    }
}
