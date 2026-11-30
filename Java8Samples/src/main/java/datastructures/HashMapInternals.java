package datastructures;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

/**
 * How HashMap picks a bucket for a key, and the traps around it: keys that all have the same
 * hash code, a key that changes after put(), and null keys in HashMap vs ConcurrentHashMap.
 *
 * <p>Keywords: HashMap internals, bucket index, hashCode, hash spreading, power of two, hash
 * collision, treeify, mutable key, null key, ConcurrentHashMap.
 *
 * <p>First written: 2026-12-01.
 */
public class HashMapInternals {

    // 1. Which bucket does a key go to?
    // A HashMap is an array of buckets. java.util.HashMap finds the bucket in two steps:
    //   hash  = h ^ (h >>> 16)   mix the top 16 bits of hashCode() into the bottom 16 bits
    //   index = (n - 1) & hash   keep only the low bits (n is the number of buckets)
    // The two methods below copy that code.
    static int hash(Object key) {
        if (key == null) {
            return 0;                        // the null key always goes to bucket 0
        }
        int h = key.hashCode();
        return h ^ (h >>> 16);
    }

    static int bucketIndex(Object key, int n) {
        return (n - 1) & hash(key);
    }

    // How many different buckets the keys 0 to 99 use when there are n buckets
    static long bucketsUsed(int n) {
        return IntStream.range(0, 100).map(key -> bucketIndex(key, n)).distinct().count();
    }

    static void showBucketIndex() {
        // Integer.hashCode() is the number itself, so these are easy to check by hand.
        System.out.println("Bucket of 17 (16 buckets): " + bucketIndex(17, 16));   // 1
        System.out.println("Bucket of 33 (16 buckets): " + bucketIndex(33, 16));   // 1, a collision

        // Why mix? (n - 1) & hash only looks at the low bits. 65536 and 131072 differ only
        // in their high bits, so without mixing they would share bucket 0.
        System.out.println("65536 and 131072 without mixing: " + (15 & 65_536) + " and "
                + (15 & 131_072));                                                  // 0 and 0
        System.out.println("65536 and 131072 with mixing: " + bucketIndex(65_536, 16)
                + " and " + bucketIndex(131_072, 16));                              // 1 and 2

        // Why is n always a power of two? 16 - 1 = 15 is 1111 in binary, so the & keeps the
        // last 4 bits: the same as hash % 16, but faster, never negative, and every bucket
        // can be used. With 10 buckets, 10 - 1 = 9 is 1001: two bits are always 0 after the
        // &, so only buckets 0, 1, 8 and 9 are used. That's why new HashMap<>(10) gets 16.
        System.out.println("Buckets used by keys 0-99, n = 16: " + bucketsUsed(16)); // 16
        System.out.println("Buckets used by keys 0-99, n = 10: " + bucketsUsed(10)); // 4
    }

    // 2. A hashCode() that always returns the same number. It still works, because equals()
    // finds the right key inside the bucket. But all keys go to ONE bucket, so get() checks
    // them one by one: O(n) instead of O(1).
    // Java 8 limits the damage: when one bucket gets more than 8 entries (and the table has
    // at least 64 buckets), its linked list becomes a red-black tree, sorted by hash code, so
    // get() is O(log n). But keys with the SAME hash code can only be sorted if they are
    // Comparable (like String). SameHashKey isn't, so here get() still checks them one by one.
    // With fewer than 64 buckets, HashMap doubles the table instead.
    record SameHashKey(String name) {
        @Override
        public int hashCode() {
            return 42;                       // allowed, but a very bad hash code
        }
    }

    static void showSameHashCode() {
        Map<SameHashKey, Integer> map = new HashMap<>();
        for (int i = 0; i < 1000; i++) {
            map.put(new SameHashKey("key" + i), i);
        }
        System.out.println("Size: " + map.size());                                 // 1000
        System.out.println("get(key500): " + map.get(new SameHashKey("key500")));  // 500
        System.out.println("Buckets of two keys: " + bucketIndex(new SameHashKey("a"), 16)
                + " and " + bucketIndex(new SameHashKey("b"), 16));                // 10 and 10
    }

    // 3. A key that changes after put(). The entry stays in the bucket of the OLD hash code.
    // get(key) now looks in the bucket of the NEW hash code and finds nothing. A new "Asha"
    // key looks in the right bucket, but equals() fails because the stored key says "Mira".
    // The entry is still in the map, but get() and remove() can't reach it.
    // Fix: use keys that can't change (String, Integer, a record). See oop/ImmutableKey.
    static class MutableKey {
        String name;

        MutableKey(String name) {
            this.name = name;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof MutableKey other && name.equals(other.name);
        }

        @Override
        public int hashCode() {
            return name.hashCode();
        }
    }

    static void showMutableKey() {
        Map<MutableKey, String> map = new HashMap<>();
        MutableKey key = new MutableKey("Asha");
        map.put(key, "Engineer");
        key.name = "Mira";                   // the hash code changes: bucket 4 -> 15
        System.out.println("Size: " + map.size());                                 // 1
        System.out.println("get(key): " + map.get(key));                           // null
        System.out.println("get(new Asha key): " + map.get(new MutableKey("Asha"))); // null
    }

    // 4. HashMap allows one null key (bucket 0). ConcurrentHashMap throws an exception for a
    // null key or value. Why? If get(key) returns null, you can't tell "no such key" from
    // "the value is null". A HashMap can check with containsKey(), but in a concurrent map
    // another thread can change the map between the two calls.
    static void showNullKey() {
        Map<String, Integer> hashMap = new HashMap<>();
        hashMap.put(null, 1);
        System.out.println("HashMap get(null): " + hashMap.get(null));             // 1

        Map<String, Integer> concurrentMap = new ConcurrentHashMap<>();
        try {
            concurrentMap.put(null, 1);
        } catch (NullPointerException e) {
            System.out.println("ConcurrentHashMap put(null, 1): NullPointerException"); // thrown
        }
    }

    public static void main(String[] args) {
        System.out.println("1. Which bucket");
        showBucketIndex();
        System.out.println("\n2. The same hash code for every key");
        showSameHashCode();
        System.out.println("\n3. A key that changes after put()");
        showMutableKey();
        System.out.println("\n4. null keys");
        showNullKey();
    }
}
