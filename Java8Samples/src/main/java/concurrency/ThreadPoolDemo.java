package concurrency;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * A ThreadPoolExecutor with 1 thread and room for 1 waiting task gets a 3rd task. AbortPolicy
 * rejects it with an exception, and CallerRunsPolicy makes the caller run it.
 *
 * <p>Keywords: ThreadPoolExecutor, core pool size, maximum pool size, keep-alive time, bounded
 * queue, ArrayBlockingQueue, rejection policy, AbortPolicy, CallerRunsPolicy,
 * RejectedExecutionException, newFixedThreadPool, unbounded queue, back-pressure.
 *
 * <p>First written: 2026-12-01.
 */
public class ThreadPoolDemo {

    // The main settings of a ThreadPoolExecutor:
    // - core size: the threads the pool keeps, even when they have nothing to do.
    // - queue: where new tasks wait while every thread is busy.
    // - max size: the most threads the pool may have.
    // - keep-alive time: how long an extra thread (above the core size) may sit idle
    //   before it is stopped.
    //
    // What happens to a new task, in this order:
    // 1. Fewer threads than the core size? Start a new thread for the task.
    // 2. Otherwise, put the task in the queue.
    // 3. Queue full? Start an extra thread, if the pool is below the max size.
    // 4. Otherwise, reject the task. The rejection policy decides what that means.
    // Surprise: extra threads start only when the queue is full. With a queue that has no
    // limit, the pool never grows above its core size.
    //
    // Executors.newFixedThreadPool(n) uses a LinkedBlockingQueue with no limit. If tasks come
    // in faster than they finish, the queue grows until the app runs out of memory
    // (OutOfMemoryError). In real code, create a ThreadPoolExecutor with a bounded queue and
    // a rejection policy, as below. (newCachedThreadPool() has the opposite problem: no
    // limit on the number of threads.)
    //
    // The 4 built-in rejection policies:
    // - AbortPolicy (the default): throw RejectedExecutionException.
    // - CallerRunsPolicy: the thread that called execute() runs the task itself. While it is
    //   busy, it can't send more tasks, so the work slows down instead of piling up.
    // - DiscardPolicy drops the new task, and DiscardOldestPolicy drops the oldest waiting
    //   task. Both lose work without telling anyone.

    public static void main(String[] args) throws InterruptedException {
        System.out.println("AbortPolicy:");
        runThreeTasks(new ThreadPoolExecutor.AbortPolicy());
        System.out.println("CallerRunsPolicy:");
        runThreeTasks(new ThreadPoolExecutor.CallerRunsPolicy());
    }

    private static void runThreeTasks(RejectedExecutionHandler policy)
            throws InterruptedException {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                1, 1,                                    // core size 1, max size 1
                0, TimeUnit.SECONDS,                     // keep-alive (no extra threads here)
                new ArrayBlockingQueue<>(1),             // room for only 1 waiting task
                job -> new Thread(job, "pool-thread"),   // gives the thread a clear name
                policy);
        CountDownLatch release = new CountDownLatch(1);

        // Task 1 takes the only thread and keeps it busy until we open the latch. So the
        // pool stays full while we add more tasks, and the output is the same on every run.
        pool.execute(() -> {
            waitFor(release);
            printThread("task 1");                       // task 1 ran on: pool-thread
        });
        pool.execute(() -> printThread("task 2"));       // task 2 ran on: pool-thread (later)
        System.out.println("threads: " + pool.getPoolSize()
                + ", tasks waiting: " + pool.getQueue().size()); // threads: 1, tasks waiting: 1

        // Task 3: the thread is busy, the queue is full and the pool is at its max size.
        try {
            // CallerRunsPolicy: execute() runs it right here, so "task 3 ran on: main"
            pool.execute(() -> printThread("task 3"));
        } catch (RejectedExecutionException e) {
            // AbortPolicy: execute() throws, and task 3 never runs
            System.out.println("task 3 rejected: " + e.getClass().getSimpleName());
        }

        release.countDown();                             // task 1 ends, then task 2 runs
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
    }

    private static void printThread(String task) {
        System.out.println(task + " ran on: " + Thread.currentThread().getName());
    }

    private static void waitFor(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
