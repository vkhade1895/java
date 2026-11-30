package design;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * A token bucket rate limiter that is safe for many threads: each request takes a token, and
 * tokens come back at a fixed rate, worked out from the time that has passed.
 *
 * <p>Keywords: rate limiter, token bucket, fixed window, sliding window, burst, refill,
 * synchronized, LongSupplier, fake clock, HTTP 429, Redis.
 *
 * <p>First written: 2026-12-01.
 */
public class RateLimiter {

    // The problem: stop one client from sending too many requests, for example at most 3 at
    // once and then 1 more each second. Extra requests get HTTP 429 (Too Many Requests).
    //
    // Token bucket: the bucket holds up to "capacity" tokens and starts full. Each request
    // takes one token, and with no token left the request is rejected. Tokens come back at
    // "refillPerSecond". There is no timer thread: each call adds the tokens earned since the
    // last call. Short bursts (up to capacity) are allowed, but the average rate stays fixed.

    static final class TokenBucket {
        private final int capacity;
        private final double refillPerSecond;
        private final LongSupplier nanoClock;   // gives the time in nanoseconds
        private double tokens;                  // a double, so half a second gives 0.5 token
        private long lastRefillNanos;

        // The clock is passed in, so a test (or main below) can use a fake clock and decide
        // exactly when time moves. Real code passes System::nanoTime.
        TokenBucket(int capacity, double refillPerSecond, LongSupplier nanoClock) {
            this.capacity = capacity;
            this.refillPerSecond = refillPerSecond;
            this.nanoClock = nanoClock;
            this.tokens = capacity;             // start full
            this.lastRefillNanos = nanoClock.getAsLong();
        }

        // synchronized: only one thread at a time can read and change the tokens. Without it,
        // two threads could both see "1 token left", and both would get in.
        synchronized boolean tryAcquire() {
            refill();
            if (tokens >= 1) {
                tokens--;
                return true;
            }
            return false;
        }

        private void refill() {
            long now = nanoClock.getAsLong();
            double seconds = (now - lastRefillNanos) / 1_000_000_000.0;
            // Add the tokens earned since the last call, but never more than the capacity.
            tokens = Math.min(capacity, tokens + seconds * refillPerSecond);
            lastRefillNanos = now;
        }
    }

    // Other ways to count:
    //   Fixed window: count the requests in each clock minute. Simple (Redis INCR + EXPIRE),
    //   but a client can send twice the limit around the edge: at 12:00:59 and at 12:01:00.
    //   Sliding window: count the requests in the last 60 seconds, measured from now. Exact,
    //   but it must remember the time of every request, so it uses more memory.
    //   Token bucket: allows short bursts, and needs only two numbers per client.
    // Many servers: this bucket lives in one JVM, so with 5 servers a client gets 5 times the
    // limit. Keep the buckets in Redis and update them in one step that can't be split (a Lua
    // script), as in the rate limiter answer in the system design notes (S1).
    // Ready-made libraries: Bucket4j and Resilience4j.

    public static void main(String[] args) throws InterruptedException {
        AtomicLong fakeNanos = new AtomicLong();    // a fake clock: time moves only when we say
        TokenBucket bucket = new TokenBucket(3, 1, fakeNanos::get);  // 3 tokens, +1 a second

        for (int call = 1; call <= 5; call++) {
            System.out.println("Call " + call + ": " + bucket.tryAcquire());
        }
        // Call 1: true, Call 2: true, Call 3: true, Call 4: false, Call 5: false

        fakeNanos.addAndGet(1_000_000_000L);        // 1 second later: 1 new token
        System.out.println("After 1 second: " + bucket.tryAcquire());     // true
        System.out.println("Straight after: " + bucket.tryAcquire());     // false

        // Many threads at once: 10 threads, 3 tokens, and the clock doesn't move.
        TokenBucket shared = new TokenBucket(3, 1, fakeNanos::get);
        AtomicInteger allowed = new AtomicInteger();
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Thread thread = new Thread(() -> {
                if (shared.tryAcquire()) {
                    allowed.incrementAndGet();
                }
            });
            threads.add(thread);
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join();                          // wait for all of them before printing
        }
        System.out.println("10 threads, allowed: " + allowed.get());      // 3
    }
}
