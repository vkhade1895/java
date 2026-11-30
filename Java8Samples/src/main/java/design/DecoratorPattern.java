package design;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Decorator pattern: wrap an object in another object with the same interface to add a
 * feature, and stack the wrappers in any order instead of writing a subclass for every mix.
 *
 * <p>Keywords: Decorator pattern, wrapper, composition over inheritance, has-a vs is-a,
 * BufferedReader, InputStreamReader, Collections.unmodifiableList, view vs copy.
 *
 * <p>First written: 2026-12-01.
 */
public class DecoratorPattern {

    // The problem: every message goes by email, and some customers also want SMS, Slack, or
    // both. With inheritance we'd need EmailSmsNotifier, EmailSlackNotifier and
    // EmailSmsSlackNotifier, and every new channel doubles the number of classes.
    // With decorators we write one small class per channel and stack them while the program
    // runs.

    interface Notifier {
        String send(String message);    // returns where the message went, so main can print it
    }

    static class EmailNotifier implements Notifier {
        @Override
        public String send(String message) {
            return "email(" + message + ")";
        }
    }

    // A decorator IS a Notifier and also HAS a Notifier (the one it wraps). It passes the call
    // on to the wrapped object and adds its own work before or after.
    record SmsDecorator(Notifier wrapped) implements Notifier {
        @Override
        public String send(String message) {
            return wrapped.send(message) + " sms(" + message + ")";
        }
    }

    record SlackDecorator(Notifier wrapped) implements Notifier {
        @Override
        public String send(String message) {
            return wrapped.send(message) + " slack(" + message + ")";
        }
    }

    // Composition over inheritance: the decorators hold a Notifier (composition, "has-a")
    // instead of extending EmailNotifier (inheritance, "is-a"). So any mix can be built while
    // the program runs, and EmailNotifier never has to change.
    //
    // In the JDK:
    //   new BufferedReader(new InputStreamReader(in)): InputStreamReader turns bytes into
    //   characters, and BufferedReader adds a buffer and readLine(). Each one wraps the next.
    //   Collections.unmodifiableList(list): wraps a list and blocks every change (see main).

    public static void main(String[] args) {
        Notifier email = new EmailNotifier();
        System.out.println("Email: " + email.send("Hi"));                // email(Hi)

        Notifier emailAndSms = new SmsDecorator(email);
        System.out.println("Email + SMS: " + emailAndSms.send("Hi"));    // email(Hi) sms(Hi)

        Notifier all = new SlackDecorator(new SmsDecorator(new EmailNotifier()));
        System.out.println("All three: " + all.send("Hi"));  // email(Hi) sms(Hi) slack(Hi)

        // The outer wrapper runs last here, because each decorator calls the wrapped one first.
        Notifier otherOrder = new SmsDecorator(new SlackDecorator(new EmailNotifier()));
        System.out.println("Other order: " + otherOrder.send("Hi"));
        // email(Hi) slack(Hi) sms(Hi)

        // A JDK decorator: unmodifiableList wraps the list and blocks changes made through it.
        List<String> names = new ArrayList<>(List.of("Asha"));
        List<String> readOnly = Collections.unmodifiableList(names);
        try {
            readOnly.add("Ravi");
        } catch (UnsupportedOperationException e) {
            System.out.println("readOnly.add(): " + e.getClass().getSimpleName());
            // readOnly.add(): UnsupportedOperationException
        }
        // Trap: it's a wrapper (a view), not a copy, so changes to the original list still show
        // through. List.copyOf(names) makes a real copy that can't change.
        names.add("Ravi");
        System.out.println("readOnly now: " + readOnly);       // readOnly now: [Asha, Ravi]
    }
}
