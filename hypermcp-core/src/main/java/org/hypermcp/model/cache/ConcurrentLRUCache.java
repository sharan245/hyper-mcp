package org.hypermcp.model.cache;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;

/**
 * Created by: Sharan MH
 * on: 20/02/26
 */

@Slf4j
public class ConcurrentLRUCache<K, V>{

    private final Map<K, V> cache;

    public ConcurrentLRUCache(int capacity) {
        log.info("LRU Cache map create with capacity: {}",capacity);

        this.cache = Collections.synchronizedMap( //thread safe
                new LinkedHashMap<K, V>(capacity, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                        return size() > capacity;
                    }
                }
        );
    }

    public Optional<V> get(K key) {
        return Optional.ofNullable(cache.get(key));
    }

    public Optional<V> computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
        synchronized (cache) {
            return Optional.ofNullable(cache.computeIfAbsent(key, mappingFunction));
        }
    }

    public void put(K key, V value) {
        cache.put(key, value);
    }

    public void remove(K key) {
        cache.remove(key);
    }

    static void main(String[] args) {
        ConcurrentLRUCache<Integer, String> cache = new ConcurrentLRUCache<>(3);

        cache.put(1, "One");
        cache.put(2, "Two");
        cache.put(3, "Three");
        cache.put(4, "Four"); // 1 will be removed

        log.info(cache.cache.toString()); // {2=Two, 3=Three, 4=Four}
    }


}
