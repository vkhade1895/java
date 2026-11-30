package datastructures;

import java.util.Objects;

/**
 * A small HashMap written by hand: an array of buckets, where each bucket is a linked list
 * of nodes. It has put, get, remove and size, and doubles the array when it is 75% full.
 *
 * <p>Keywords: implement your own HashMap, buckets, separate chaining, linked list, hash
 * collision, load factor, resize, rehash, generic array.
 *
 * <p>First written: 2026-12-01.
 */
public class MyHashMap<K, V> {

    // One key-value pair. "next" links the pairs that share a bucket (a collision).
    private static class Node<K, V> {
        final K key;
        V value;
        Node<K, V> next;

        Node(K key, V value, Node<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    // java.util.HashMap starts with 16 buckets. We start with 4, so main can show a resize.
    private Node<K, V>[] buckets = newArray(4);
    private int size;

    // Speed of put, get and remove: O(1) on average, because the hash code jumps straight to
    // one bucket, and a bucket holds only a few nodes. O(n) in the worst case: if every key
    // has the same hash code, all nodes are in one list and we check them one by one.

    public V put(K key, V value) {
        int index = indexFor(key, buckets.length);
        for (Node<K, V> node = buckets[index]; node != null; node = node.next) {
            if (Objects.equals(node.key, key)) {         // the key is already here: update it
                V oldValue = node.value;
                node.value = value;
                return oldValue;
            }
        }
        buckets[index] = new Node<>(key, value, buckets[index]); // add at the front of the list
        size++;
        if (size > buckets.length * 0.75) {              // the load factor: 75% full
            resize();
        }
        return null;
    }

    public V get(K key) {
        int index = indexFor(key, buckets.length);
        for (Node<K, V> node = buckets[index]; node != null; node = node.next) {
            if (Objects.equals(node.key, key)) {
                return node.value;
            }
        }
        return null;                                     // not found
    }

    public V remove(K key) {
        int index = indexFor(key, buckets.length);
        Node<K, V> previous = null;
        for (Node<K, V> node = buckets[index]; node != null; node = node.next) {
            if (Objects.equals(node.key, key)) {
                if (previous == null) {
                    buckets[index] = node.next;          // it was the first node in the bucket
                } else {
                    previous.next = node.next;           // link around it
                }
                size--;
                return node.value;
            }
            previous = node;
        }
        return null;
    }

    public int size() {
        return size;
    }

    // The bucket depends on the array length, so after doubling, a key may belong in a
    // different bucket. That's why every node is added again. This is O(n), but it happens
    // rarely (only when the size doubles), so put() is still O(1) on average.
    private void resize() {
        Node<K, V>[] oldBuckets = buckets;
        buckets = newArray(oldBuckets.length * 2);
        for (Node<K, V> head : oldBuckets) {
            for (Node<K, V> node = head; node != null; node = node.next) {
                int index = indexFor(node.key, buckets.length);
                buckets[index] = new Node<>(node.key, node.value, buckets[index]);
            }
        }
    }

    // floorMod, not %: hashCode() can be negative, and -7 % 4 is -3, a crash with
    // ArrayIndexOutOfBoundsException. The null key goes to bucket 0, like in java.util.HashMap.
    // (java.util.HashMap uses (n - 1) & hash instead. See HashMapInternals.)
    private static int indexFor(Object key, int length) {
        return key == null ? 0 : Math.floorMod(key.hashCode(), length);
    }

    // new Node<K, V>[4] doesn't compile, because Java can't create an array of a generic type.
    // So we create a Node<?, ?>[] and cast it. The cast is safe because only this class uses
    // the array, and the @SuppressWarnings line tells javac that we checked it.
    @SuppressWarnings("unchecked")
    private static <K, V> Node<K, V>[] newArray(int length) {
        return (Node<K, V>[]) new Node<?, ?>[length];
    }

    public static void main(String[] args) {
        MyHashMap<String, Integer> ages = new MyHashMap<>();
        ages.put("Asha", 30);
        ages.put("Ravi", 25);
        System.out.println("get(Asha): " + ages.get("Asha"));                          // 30
        System.out.println("put(Asha, 31) returns the old value: " + ages.put("Asha", 31)); // 30
        System.out.println("get(Asha) after the update: " + ages.get("Asha"));         // 31
        System.out.println("get(Nobody): " + ages.get("Nobody"));                     // null
        System.out.println("remove(Ravi): " + ages.remove("Ravi"));                   // 25
        System.out.println("size after remove: " + ages.size());                       // 1

        // Resize: 4 buckets x 0.75 = 3, so the 4th entry doubles the array to 8 buckets.
        MyHashMap<Integer, String> numbers = new MyHashMap<>();
        numbers.put(1, "one");
        numbers.put(2, "two");
        numbers.put(3, "three");
        System.out.println("Buckets with 3 entries: " + numbers.buckets.length);       // 4
        numbers.put(9, "nine");
        System.out.println("Buckets with 4 entries: " + numbers.buckets.length);       // 8

        // Integer.hashCode() is the number itself, so 1 and 9 share bucket 1 (9 % 8 = 1).
        System.out.println("get(1) and get(9), same bucket: " + numbers.get(1) + ", "
                + numbers.get(9));                                                      // one, nine
        System.out.println("remove(9), then get(1): " + numbers.remove(9) + ", "
                + numbers.get(1));                                                      // nine, one
        System.out.println("size: " + numbers.size());                                 // 3
    }
}
