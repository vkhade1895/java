package design;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/**
 * The Proxy pattern: a stand-in object with the same interface runs extra code ("begin" and
 * "commit") around each call to the real object. This is how Spring's @Transactional works.
 *
 * <p>Keywords: Proxy pattern, java.lang.reflect.Proxy, InvocationHandler, dynamic proxy, CGLIB,
 * Spring AOP, @Transactional, self-invocation, proxy vs decorator.
 *
 * <p>First written: 2026-12-01.
 */
public class ProxyPattern {

    // Every step is added to this list, so main can print what ran and in which order.
    static final List<String> LOG = new ArrayList<>();

    interface PaymentService {
        void pay(int amount);

        void audit(String action);
    }

    static class RealPaymentService implements PaymentService {
        @Override
        public void pay(int amount) {
            LOG.add("pay " + amount);
            this.audit("pay");          // "this" is the real object, not the proxy (Part 3)
        }

        @Override
        public void audit(String action) {
            LOG.add("audit " + action);
        }
    }

    // Part 1: a proxy written by hand. It has the same interface, holds the real object, and
    // adds begin/commit around each call. The caller can't tell that it's a proxy.
    static class TransactionProxy implements PaymentService {
        private final PaymentService target;

        TransactionProxy(PaymentService target) {
            this.target = target;
        }

        @Override
        public void pay(int amount) {
            LOG.add("begin pay");
            target.pay(amount);
            LOG.add("commit pay");
        }

        @Override
        public void audit(String action) {
            LOG.add("begin audit");          // the same code again: every method needs a copy
            target.audit(action);
            LOG.add("commit audit");
        }
    }

    // Part 2: a JDK dynamic proxy. Java makes the proxy class while the program runs, and sends
    // every call, for every method, to ONE InvocationHandler. No copy for each method.
    static PaymentService dynamicProxy(PaymentService target) {
        InvocationHandler handler = (proxy, method, args) -> {
            LOG.add("begin " + method.getName());
            Object result = method.invoke(target, args);  // call the real object
            LOG.add("commit " + method.getName());        // a real one rolls back on an error
            return result;
        };
        return (PaymentService) Proxy.newProxyInstance(PaymentService.class.getClassLoader(),
                new Class<?>[] {PaymentService.class}, handler);
    }

    // Part 3, the trap: pay() calls this.audit(). "this" is the real object, so that call
    // never goes through the proxy and gets no begin/commit of its own.
    // Spring's @Transactional works the same way: other beans get a proxy, which starts and
    // commits the transaction around the real method. So a call from inside the same class
    // skips it. For example, @Transactional(propagation = REQUIRES_NEW) on audit(), meant to
    // keep the audit row even if the payment fails, is silently ignored when pay() calls it.
    // TransactionTrapsService in the springboot package shows this trap with a real database.
    // Fix: move audit() to another bean, so the call goes through that bean's proxy.
    //
    // A JDK proxy only implements interfaces, so it needs one, and it is NOT a
    // RealPaymentService (see main). Spring Boot uses CGLIB proxies by default: CGLIB makes a
    // subclass of your class while the program runs. It can't subclass a final class, and it
    // can't override final or private methods, so calls to those methods skip the proxy too.
    //
    // Proxy vs decorator: both wrap an object that has the same interface. A decorator adds a
    // feature, and you stack it yourself (DecoratorPattern.java). A proxy controls access to
    // the object (transactions, security, caching, lazy loading). A framework usually creates
    // it, so the caller doesn't even know it's there.

    public static void main(String[] args) {
        PaymentService real = new RealPaymentService();

        System.out.println("Part 1: a proxy written by hand");
        new TransactionProxy(real).pay(100);
        System.out.println(takeLog());          // [begin pay, pay 100, audit pay, commit pay]

        System.out.println("Part 2: a JDK dynamic proxy");
        PaymentService proxy = dynamicProxy(real);
        proxy.pay(200);
        List<String> payLog = takeLog();
        System.out.println(payLog);             // [begin pay, pay 200, audit pay, commit pay]
        System.out.println("Is a proxy: " + Proxy.isProxyClass(proxy.getClass()));  // true
        System.out.println("Is a RealPaymentService: "
                + (proxy instanceof RealPaymentService));                       // false

        System.out.println("Part 3: the trap");
        System.out.println("audit() inside pay() went through the proxy: "
                + payLog.contains("begin audit"));                              // false
        proxy.audit("refund");
        System.out.println("audit() called from outside: " + takeLog());
        // audit() called from outside: [begin audit, audit refund, commit audit]
    }

    // Returns what was logged so far, and empties the log for the next part.
    private static List<String> takeLog() {
        List<String> copy = List.copyOf(LOG);
        LOG.clear();
        return copy;
    }
}
