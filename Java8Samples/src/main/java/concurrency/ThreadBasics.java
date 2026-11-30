package concurrency;

import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Thread basics: three ways to run code on another thread, start() vs run(), join(), and the
 * states a thread goes through.
 *
 * <p>Keywords: Thread, Runnable, Callable, Future, ExecutorService, ExecutionException,
 * start vs run, join, thread states, getState, sleep vs wait, shutdown vs shutdownNow.
 *
 * <p>First written: 2026-12-01.
 */
public class ThreadBasics {

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        threeWaysToRunCode();
        startVersusRun();
        threadStates();
    }

    // Way 1: extend Thread and put the work in run().
    // Ways 2 and 3 are usually better: a class can extend only one class, and a Runnable or
    // Callable is only the job, so a thread pool can run it on a thread it already has.
    static class HelloThread extends Thread {
        HelloThread() {
            super("hello-thread");                       // the thread's name
        }

        @Override
        public void run() {
            System.out.println("1. extends Thread, runs on: " + getName()); // hello-thread
        }
    }

    private static void threeWaysToRunCode() throws InterruptedException, ExecutionException {
        Thread first = new HelloThread();
        first.start();
        first.join();                                    // wait here until "first" is done

        // Way 2: a Runnable (here a lambda) given to a new Thread. run() returns nothing and
        // can't throw a checked exception.
        Runnable job = () -> System.out.println("2. Runnable, runs on: "
                + Thread.currentThread().getName());     // runnable-thread
        Thread second = new Thread(job, "runnable-thread");
        second.start();
        second.join();

        // Way 3: a Callable sent to a thread pool (an ExecutorService). call() returns a
        // value and may throw a checked exception. submit() gives back a Future at once,
        // and get() waits until the result is ready.
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<Integer> price = () -> 6 * 7;
        Future<Integer> result = pool.submit(price);
        System.out.println("3. Callable returned: " + result.get());     // 42

        // If call() throws, get() throws an ExecutionException with the real error inside.
        Callable<Integer> broken = () -> {
            throw new IOException("price file missing");  // a checked exception is allowed
        };
        try {
            pool.submit(broken).get();
        } catch (ExecutionException e) {
            // java.io.IOException: price file missing
            System.out.println("3. Callable failed: " + e.getCause());
        }

        // shutdown(): accept no new tasks, but finish the running and the waiting ones.
        // shutdownNow(): accept no new tasks, interrupt the running ones, and return the
        // waiting ones that never started.
        // Forget both, and the pool's threads keep the program alive after main() ends.
        // (Since Java 19, try-with-resources works too: close() calls shutdown() and waits.)
        pool.shutdown();
    }

    // start() creates a new thread, and the new thread calls run().
    // Calling run() yourself is a normal method call: no new thread, so it runs on "main".
    private static void startVersusRun() throws InterruptedException {
        Thread worker = new Thread(
                () -> System.out.println("job runs on: " + Thread.currentThread().getName()),
                "worker");
        System.out.println("calling run():");
        worker.run();                                    // job runs on: main
        System.out.println("calling start():");
        worker.start();                                  // job runs on: worker
        worker.join();

        try {
            worker.start();                              // a thread can start only once
        } catch (IllegalThreadStateException e) {
            // IllegalThreadStateException
            System.out.println("second start(): " + e.getClass().getSimpleName());
        }
    }

    // getState() tells you which of these 6 states a thread is in:
    //   NEW           - created, but start() not called yet
    //   RUNNABLE      - running, or ready to run as soon as a CPU core is free
    //   BLOCKED       - waiting to enter a synchronized block that another thread holds
    //   WAITING       - waiting with no time limit: wait(), join()
    //   TIMED_WAITING - waiting with a time limit: sleep(ms), wait(ms), join(ms)
    //   TERMINATED    - run() has finished
    //
    // sleep() vs wait():
    // - Thread.sleep(ms) only pauses. The thread keeps every lock it holds.
    // - obj.wait() must be called inside synchronized (obj), or it throws
    //   IllegalMonitorStateException. It gives the lock back while it waits, so another
    //   thread can take the lock and call obj.notify() to wake it up (see OddEvenPrinter).
    private static void threadStates() throws InterruptedException {
        Thread sleeper = new Thread(() -> {
            try {
                Thread.sleep(10_000);                    // sleep for 10 seconds...
            } catch (InterruptedException e) {
                // ...unless another thread calls interrupt(). Then this thread just ends.
            }
        });
        System.out.println("before start(): " + sleeper.getState());     // NEW
        sleeper.start();

        // The new thread needs a moment to start and fall asleep (until then it is
        // RUNNABLE). Waiting for that makes the output the same on every run.
        while (sleeper.getState() != Thread.State.TIMED_WAITING) {
            Thread.sleep(1);
        }
        System.out.println("while sleeping: " + sleeper.getState());     // TIMED_WAITING

        sleeper.interrupt();                             // wake it up: no need to wait 10 s
        sleeper.join();
        System.out.println("after join(): " + sleeper.getState());       // TERMINATED
        System.out.println("main thread: " + Thread.currentThread().getState()); // RUNNABLE
    }
}
