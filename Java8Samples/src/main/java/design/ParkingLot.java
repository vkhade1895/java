package design;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A small low-level design: a parking lot that parks a vehicle in the first free spot that is
 * big enough, gives back a ticket, and frees the spot when the vehicle leaves.
 *
 * <p>Keywords: low-level design (LLD), parking lot, object-oriented design, enum, record,
 * Optional, synchronized, first fit, Strategy for pricing.
 *
 * <p>First written: 2026-12-01.
 */
public class ParkingLot {

    // How to answer a low-level design question, step by step (this class follows the steps):
    // 1. Requirements: ask what it must do, and agree on what is left out.
    //    Must: three spot sizes; park a vehicle in the first free spot that is big enough;
    //    give a ticket; leaving frees the spot. Left out for now: payment, floors, gates.
    // 2. Main classes: the nouns in the requirements. VehicleSize, Vehicle, Spot, Ticket and
    //    ParkingLot.
    // 3. Relationships: a ParkingLot has many Spots. A Spot holds at most one Vehicle. A
    //    Ticket links a Vehicle to the Spot it is parked in.
    // 4. Code: the two main methods, park() and leave(). The rules live in ParkingLot.
    // 5. How to extend: see the comment before main.

    // Written from small to big, because enums compare in the order they are written.
    enum VehicleSize { SMALL, MEDIUM, LARGE }

    // Records, because a vehicle and a ticket never change after they are made.
    record Vehicle(String plate, VehicleSize size) {
    }

    record Ticket(int spotNumber, Vehicle vehicle) {
    }

    // A class, not a record, because the vehicle in a spot changes.
    static final class Spot {
        private final int number;
        private final VehicleSize size;
        private Vehicle vehicle;                // null when the spot is free

        Spot(int number, VehicleSize size) {
            this.number = number;
            this.size = size;
        }

        // Free, and the vehicle is not bigger than the spot.
        boolean canTake(Vehicle newVehicle) {
            return vehicle == null && newVehicle.size().compareTo(size) <= 0;
        }
    }

    private final List<Spot> spots = new ArrayList<>();

    ParkingLot(VehicleSize... spotSizes) {
        for (VehicleSize size : spotSizes) {
            spots.add(new Spot(spots.size() + 1, size));     // spot numbers start at 1
        }
    }

    // A full lot returns Optional.empty() instead of throwing an exception. A full lot is a
    // normal case, not a bug, and Optional makes the caller handle it (show "Lot full").
    // Exceptions are for real mistakes, like an old or fake ticket (see leave()).
    // synchronized: two cars that arrive at the same time can't get the same spot.
    synchronized Optional<Ticket> park(Vehicle vehicle) {
        for (Spot spot : spots) {
            if (spot.canTake(vehicle)) {
                spot.vehicle = vehicle;
                return Optional.of(new Ticket(spot.number, vehicle));
            }
        }
        return Optional.empty();
    }

    // Check the ticket first: an old or fake ticket must not free a spot that another vehicle
    // is using now. (A ticket has no id, so if the same car comes back to the same spot, its
    // old ticket equals the new one and still works.)
    synchronized void leave(Ticket ticket) {
        Spot spot = spots.get(ticket.spotNumber() - 1);
        if (!ticket.vehicle().equals(spot.vehicle)) {
            throw new IllegalArgumentException("Not a valid ticket for spot " + spot.number);
        }
        spot.vehicle = null;
    }

    // 5. How to extend:
    //    Pricing: add the entry time to Ticket and a PricingStrategy interface (per hour, flat
    //    rate, weekend), and let leave() return the price. A new rule is a new class.
    //    More floors: a list of floors, each with its own spots.
    //    A new spot type, like an electric car charger: a new enum value and a check in canTake().
    //    "First free spot" can give a big spot to a small car (see the bus below). Ask whether
    //    "best fit" (the smallest free spot that is big enough) is better.

    public static void main(String[] args) {
        // Spot 1 is small, spot 2 is medium and spot 3 is large.
        ParkingLot lot = new ParkingLot(VehicleSize.SMALL, VehicleSize.MEDIUM, VehicleSize.LARGE);

        Ticket car1 = lot.park(new Vehicle("CAR-1", VehicleSize.MEDIUM)).orElseThrow();
        System.out.println("Car 1 -> spot " + car1.spotNumber());   // 2 (spot 1 is too small)
        Ticket bike = lot.park(new Vehicle("BIKE-1", VehicleSize.SMALL)).orElseThrow();
        System.out.println("Bike -> spot " + bike.spotNumber());    // 1
        Ticket car2 = lot.park(new Vehicle("CAR-2", VehicleSize.MEDIUM)).orElseThrow();
        System.out.println("Car 2 -> spot " + car2.spotNumber());   // 3 (a car fits a big spot)

        Vehicle bus = new Vehicle("BUS-1", VehicleSize.LARGE);
        System.out.println("Bus gets a ticket: " + lot.park(bus).isPresent());  // false, full

        lot.leave(car2);                                            // spot 3 is free again
        System.out.println("Bus after car 2 leaves -> spot "
                + lot.park(bus).map(Ticket::spotNumber).orElse(-1));         // 3

        // Car 2's old ticket can't free spot 3 again: the bus is parked there now
        try {
            lot.leave(car2);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());               // Not a valid ticket for spot 3
        }
    }
}
