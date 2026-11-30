package design;

import java.util.List;

/**
 * The Factory pattern: one method decides which class to create, so callers ask the factory for
 * a Payment and never call new themselves.
 *
 * <p>Keywords: Factory pattern, simple factory, factory method, abstract factory, static factory
 * method, List.of, Executors, Calendar.getInstance, BeanFactory, Spring @Bean method.
 *
 * <p>First written: 2026-12-01.
 */
public class FactoryPattern {

    // The problem: if every caller writes "new CardPayment()", every caller must know every
    // payment class, and a new payment type means editing all of them. With a factory, only
    // one place knows the classes. Callers only know the Payment interface.

    interface Payment {
        String pay(int amount);
    }

    static class CardPayment implements Payment {
        @Override
        public String pay(int amount) {
            return "Paid " + amount + " by card";
        }
    }

    static class UpiPayment implements Payment {
        @Override
        public String pay(int amount) {
            return "Paid " + amount + " by UPI";
        }
    }

    static class CashPayment implements Payment {
        @Override
        public String pay(int amount) {
            return "Paid " + amount + " in cash";
        }
    }

    // The factory: the only place that knows which class to create for each type.
    static final class PaymentFactory {
        private PaymentFactory() {               // only a static method, so no objects needed
        }

        static Payment create(String type) {
            return switch (type) {
                case "CARD" -> new CardPayment();
                case "UPI" -> new UpiPayment();
                case "CASH" -> new CashPayment();
                // Fail fast with a clear message. Returning null would only crash later, with a
                // NullPointerException far away from the real mistake.
                default -> throw new IllegalArgumentException("Unknown payment type: " + type);
            };
        }
    }

    // Three kinds of factory (a common interview question):
    //   Simple factory   - one method with a switch that returns the right object, like
    //                      PaymentFactory.create() above. The one you will write most often.
    //   Factory method   - a parent class has an abstract create method, and each child class
    //                      decides which object to create.
    //   Abstract factory - one factory creates a whole family of objects that must match,
    //                      e.g. a Windows factory makes a Windows button AND a Windows menu.
    //
    // In the JDK: List.of(...) picks a list class for you, Executors.newFixedThreadPool(4)
    // returns a ready-made thread pool, and Calendar.getInstance() returns the right calendar
    // for your country. You never call new on the exact class.
    // In Spring: the BeanFactory (the Spring container) creates your beans, and a method with
    // the @Bean annotation is a factory method that you write yourself.
    // Spring tip: inject a Map<String, Payment> of all the Payment beans and look the type up
    // in it. Then a new payment type is just a new class, with no switch to edit.

    public static void main(String[] args) {
        // The same caller code works for every type. It only knows the Payment interface.
        for (String type : List.of("CARD", "UPI", "CASH")) {
            Payment payment = PaymentFactory.create(type);
            System.out.println(type + ": " + payment.pay(100));
        }
        // CARD: Paid 100 by card
        // UPI: Paid 100 by UPI
        // CASH: Paid 100 in cash

        try {
            PaymentFactory.create("BITCOIN");
        } catch (IllegalArgumentException e) {
            System.out.println("BITCOIN: " + e.getMessage());
            // BITCOIN: Unknown payment type: BITCOIN
        }
    }
}
