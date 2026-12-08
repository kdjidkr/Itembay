package com.itembay.shop.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@Configuration
@Profile("test")
public class InMemoryTestRedisConfig {

    @Bean
    @Primary
    public StringRedisTemplate testStringRedisTemplate() {
        return new InMemoryStringRedisTemplate();
    }

    public static class InMemoryStringRedisTemplate extends StringRedisTemplate {

        private final Map<String, Entry> store = new ConcurrentHashMap<>();
        private final ValueOperations<String, String> valueOps;

        @SuppressWarnings("unchecked")
        public InMemoryStringRedisTemplate() {
            setConnectionFactory(mock(RedisConnectionFactory.class));
            this.valueOps = mock(ValueOperations.class);
            configureValueOperations();
        }

        @Override
        public void afterPropertiesSet() {
            // Skip real RedisConnectionFactory initialization in test profile
        }

        @Override
        public ValueOperations<String, String> opsForValue() {
            return valueOps;
        }

        @Override
        public Boolean delete(String key) {
            return store.remove(key) != null;
        }

        @Override
        public Long delete(Collection<String> keys) {
            long removed = 0L;
            for (String key : keys) {
                if (store.remove(key) != null) {
                    removed++;
                }
            }
            return removed;
        }

        @Override
        public Boolean hasKey(String key) {
            return getValidValue(key) != null;
        }

        public void clearAll() {
            store.clear();
        }

        private String getValidValue(String key) {
            Entry entry = store.get(key);
            if (entry == null) {
                return null;
            }
            if (entry.expiresAtMs > 0 && System.currentTimeMillis() > entry.expiresAtMs) {
                store.remove(key, entry);
                return null;
            }
            return entry.value;
        }

        private void configureValueOperations() {
            lenient().when(valueOps.get(anyString())).thenAnswer(inv -> {
                String key = inv.getArgument(0);
                return getValidValue(key);
            });

            lenient().doAnswer(inv -> {
                String key = inv.getArgument(0);
                String val = inv.getArgument(1);
                store.put(key, new Entry(val, -1L));
                return null;
            }).when(valueOps).set(anyString(), anyString());

            lenient().doAnswer(inv -> {
                String key = inv.getArgument(0);
                String val = inv.getArgument(1);
                Duration ttl = inv.getArgument(2);
                long exp = System.currentTimeMillis() + ttl.toMillis();
                store.put(key, new Entry(val, exp));
                return null;
            }).when(valueOps).set(anyString(), anyString(), any(Duration.class));

            lenient().doAnswer(inv -> {
                String key = inv.getArgument(0);
                String val = inv.getArgument(1);
                long timeout = inv.getArgument(2);
                TimeUnit unit = inv.getArgument(3);
                long exp = System.currentTimeMillis() + unit.toMillis(timeout);
                store.put(key, new Entry(val, exp));
                return null;
            }).when(valueOps).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));

            lenient().when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenAnswer(inv -> {
                String key = inv.getArgument(0);
                String val = inv.getArgument(1);
                Duration ttl = inv.getArgument(2);
                long now = System.currentTimeMillis();
                long exp = now + ttl.toMillis();
                final boolean[] acquired = {false};
                store.compute(key, (k, existing) -> {
                    if (existing == null || (existing.expiresAtMs > 0 && now > existing.expiresAtMs)) {
                        acquired[0] = true;
                        return new Entry(val, exp);
                    }
                    return existing;
                });
                return acquired[0];
            });

            lenient().when(valueOps.increment(anyString())).thenAnswer(inv -> {
                String key = inv.getArgument(0);
                Entry updated = store.compute(key, (k, existing) -> {
                    long now = System.currentTimeMillis();
                    if (existing == null || (existing.expiresAtMs > 0 && now > existing.expiresAtMs)) {
                        return new Entry("1", -1L);
                    }
                    long next = Long.parseLong(existing.value) + 1L;
                    return new Entry(String.valueOf(next), existing.expiresAtMs);
                });
                return Long.parseLong(updated.value);
            });

            lenient().when(valueOps.decrement(anyString())).thenAnswer(inv -> {
                String key = inv.getArgument(0);
                Entry updated = store.compute(key, (k, existing) -> {
                    long now = System.currentTimeMillis();
                    if (existing == null || (existing.expiresAtMs > 0 && now > existing.expiresAtMs)) {
                        return new Entry("-1", -1L);
                    }
                    long next = Long.parseLong(existing.value) - 1L;
                    return new Entry(String.valueOf(next), existing.expiresAtMs);
                });
                return Long.parseLong(updated.value);
            });
        }

        private record Entry(String value, long expiresAtMs) {
        }
    }
}
