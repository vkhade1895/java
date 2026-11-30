package design;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The Observer pattern: a publisher keeps a list of listeners and calls all of them when an
 * order is placed, so it never needs to know what each listener does.
 *
 * <p>Keywords: Observer pattern, publish-subscribe, listener, event, loose coupling, memory
 * leak, CopyOnWriteArrayList, ApplicationEventPublisher, @EventListener, Kafka.
 *
 * <p>First written: 2026-12-01.
 */
public class ObserverPattern {

    // The problem: placeOrder() could call the email, SMS and audit code itself. Then every new
    // reaction (for example loyalty points) means editing placeOrder(). With the Observer
    // pattern, placeOrder() only says "an order was placed", and whoever cares is told.

    // It has one method, so a lambda can be a listener.
    interface OrderListener {
        void onOrderPlaced(String orderId);
    }

    // The publisher (also called the subject). It only knows the OrderListener interface.
    static class OrderEvents {
        // CopyOnWriteArrayList: a listener (or another thread) may add or remove listeners
        // while the loop below runs. A plain ArrayList would then throw
        // ConcurrentModificationException (see ModifyListWhileLooping.java). Listeners change
        // rarely and are read often, which is exactly what this list is good at.
        private final List<OrderListener> listeners = new CopyOnWriteArrayList<>();

        void addListener(OrderListener listener) {
            listeners.add(listener);
        }

        void removeListener(OrderListener listener) {
            listeners.remove(listener);
        }

        void placeOrder(String orderId) {
            // A real app would save the order here first.
            for (OrderListener listener : listeners) {
                listener.onOrderPlaced(orderId);
            }
        }
    }

    // Memory leak trap: the publisher keeps a reference to every listener. If an object adds
    // itself as a listener and never removes itself, the garbage collector can't free it while
    // the publisher is alive. Always remove a listener you don't need any more.
    //
    // In Spring: call ApplicationEventPublisher.publishEvent(new OrderPlaced(id)), and Spring
    // calls every method that has the @EventListener annotation for that event. By default
    // they run one after another in the same thread, and an exception in one stops the rest
    // (the loop above works the same way).
    // Between services, the same idea is a message broker like Kafka: the order service sends
    // an "order placed" message, and the email and SMS services each read it.

    public static void main(String[] args) {
        List<String> sent = new ArrayList<>();      // what the listeners did, so we can print it
        OrderListener email = orderId -> sent.add("email " + orderId);
        OrderListener sms = orderId -> sent.add("sms " + orderId);
        OrderListener audit = orderId -> sent.add("audit " + orderId);

        OrderEvents events = new OrderEvents();
        events.addListener(email);
        events.addListener(sms);
        events.addListener(audit);
        events.placeOrder("A1");
        System.out.println("Order A1: " + sent);    // Order A1: [email A1, sms A1, audit A1]

        // While the program runs: the customer turns SMS off, and a loyalty-points listener is
        // added. placeOrder() didn't change at all.
        sent.clear();
        events.removeListener(sms);                 // needs the same object that was added
        events.addListener(orderId -> sent.add("points " + orderId));
        events.placeOrder("A2");
        System.out.println("Order A2: " + sent);    // Order A2: [email A2, audit A2, points A2]
    }
}
