package concurrency;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Several threads count the same words in a ConcurrentHashMap. "Get, then put" loses counts
 * even on this thread-safe map, while merge() adds each word in one safe step.
 *
 * <p>Keywords: ConcurrentHashMap, race condition, check-then-act, compound action, lost
 * update, atomic, merge, compute, putIfAbsent, word count.
 *
 * <p>First written: 2026-12-01.
 */
public class ConcurrentMapCounting {

    private static final List<String> WORDS = List.of("java", "spring", "java", "kafka");
    private static final int THREADS = 4;
    private static final int ROUNDS = 2_500;
    // 4 threads x 2,500 rounds x 4 words = 40,000 words counted in total

    public static void main(String[] args) throws InterruptedException {
        // WRONG: "check, then put". get() is thread-safe and put() is thread-safe, but the
        // pair is not: nothing stops another thread between them. Two threads can both read
        // 7 and both write 8, so one count is lost. Collections.synchronizedMap() and
        // Hashtable have the same problem. So does "if (!map.containsKey(k)) map.put(k, v)":
        // use putIfAbsent() or computeIfAbsent() instead.
        Map<String, Integer> unsafeCounts = new ConcurrentHashMap<>();
        countInThreads(word -> {
            Integer count = unsafeCounts.get(word);                  // 1. read
            unsafeCounts.put(word, count == null ? 1 : count + 1);   // 2. write
        });
        // A different number on every run, usually less than 40000
        System.out.println("get, then put: " + total(unsafeCounts));

        // RIGHT: merge() reads, adds and writes in one atomic step. The map locks the bucket
        // of that key while it works, so no other thread can get in between. This works too:
        //   counts.compute(word, (w, count) -> count == null ? 1 : count + 1);
        Map<String, Integer> counts = new ConcurrentHashMap<>();
        countInThreads(word -> counts.merge(word, 1, Integer::sum));
        System.out.println("merge(): " + total(counts));                   // 40000
        // {java=20000, kafka=10000, spring=10000} (a TreeMap prints the words in order)
        System.out.println("merge() counts: " + new TreeMap<>(counts));
    }

    // Each thread counts the 4 words, 2,500 times. All the threads share the same map.
    private static void countInThreads(Consumer<String> countWord) throws InterruptedException {
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            Thread thread = new Thread(() -> {
                for (int round = 0; round < ROUNDS; round++) {
                    WORDS.forEach(countWord);
                }
            });
            threads.add(thread);
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
    }

    private static int total(Map<String, Integer> counts) {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }
}
