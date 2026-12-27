package airport.model;

import java.util.Comparator;
import java.util.Objects;

/**
 * Represents a single flight in the airport scheduling system.
 */
public class Flight implements Comparable<Flight> {
    private final String flightNumber;
    private final String origin;
    private final String destination;
    private final int scheduledDepartureMin; // minutes from 00:00 (0..1439)
    private final int scheduledArrivalMin;
    private int delayMinutes;
    private String status; // ON_TIME, DELAYED, BOARDING, DEPARTED

    public Flight(String flightNumber, String origin, String destination,
                  int scheduledDepartureMin, int scheduledArrivalMin,
                  int delayMinutes, String status) {
        if (flightNumber == null || flightNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Flight number cannot be empty.");
        }
        if (origin == null || origin.trim().isEmpty() || destination == null || destination.trim().isEmpty()) {
            throw new IllegalArgumentException("Origin and destination cannot be empty.");
        }
        if (scheduledDepartureMin < 0 || scheduledArrivalMin < 0) {
            throw new IllegalArgumentException("Scheduled times cannot be negative.");
        }
        if (delayMinutes < 0) {
            throw new IllegalArgumentException("Delay minutes cannot be negative.");
        }

        this.flightNumber = flightNumber.trim().toUpperCase();
        this.origin = origin.trim().toUpperCase();
        this.destination = destination.trim().toUpperCase();
        this.scheduledDepartureMin = scheduledDepartureMin;
        this.scheduledArrivalMin = scheduledArrivalMin;
        this.delayMinutes = delayMinutes;
        this.status = (status == null || status.trim().isEmpty())
                ? (delayMinutes > 0 ? "DELAYED" : "ON_TIME")
                : status.trim().toUpperCase();
    }

    public String getFlightNumber() {
        return flightNumber;
    }

    public String getOrigin() {
        return origin;
    }

    public String getDestination() {
        return destination;
    }

    public int getScheduledDepartureMin() {
        return scheduledDepartureMin;
    }

    public int getScheduledArrivalMin() {
        return scheduledArrivalMin;
    }

    public int getDelayMinutes() {
        return delayMinutes;
    }

    public String getStatus() {
        return status;
    }

    public int getEffectiveDepartureMin() {
        return scheduledDepartureMin + delayMinutes;
    }

    public int getEffectiveArrivalMin() {
        return scheduledArrivalMin + delayMinutes;
    }

    public void applyDelay(int additionalMinutes) {
        if (additionalMinutes < 0) {
            throw new IllegalArgumentException("Additional delay cannot be negative.");
        }
        this.delayMinutes += additionalMinutes;
        if (this.delayMinutes > 0 && !"DEPARTED".equals(this.status)) {
            this.status = "DELAYED";
        }
    }

    public void setStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new IllegalArgumentException("Status cannot be empty.");
        }
        this.status = status.trim().toUpperCase();
    }

    public static String formatTime(int totalMinutes) {
        int days = totalMinutes / 1440;
        int rem = totalMinutes % 1440;
        int hours = rem / 60;
        int mins = rem % 60;
        if (days > 0) {
            return String.format("%02d:%02d (+%dd)", hours, mins, days);
        }
        return String.format("%02d:%02d", hours, mins);
    }

    public static int parseTime(String hhmm) {
        if (hhmm == null || !hhmm.trim().matches("\\d{1,2}:\\d{2}")) {
            throw new IllegalArgumentException("Time must be in HH:mm format (e.g., 14:30).");
        }
        String[] parts = hhmm.trim().split(":");
        int h = Integer.parseInt(parts[0]);
        int m = Integer.parseInt(parts[1]);
        if (h < 0 || h > 23 || m < 0 || m > 59) {
            throw new IllegalArgumentException("Invalid time value: " + hhmm);
        }
        return h * 60 + m;
    }

    // Natural ordering: by effective departure time, then flight number
    @Override
    public int compareTo(Flight other) {
        int cmp = Integer.compare(this.getEffectiveDepartureMin(), other.getEffectiveDepartureMin());
        if (cmp != 0) return cmp;
        return this.flightNumber.compareTo(other.flightNumber);
    }

    public static final Comparator<Flight> BY_DEPARTURE = Flight::compareTo;

    public static final Comparator<Flight> BY_ARRIVAL = (a, b) -> {
        int cmp = Integer.compare(a.getEffectiveArrivalMin(), b.getEffectiveArrivalMin());
        return (cmp != 0) ? cmp : a.flightNumber.compareTo(b.flightNumber);
    };

    public static final Comparator<Flight> BY_DELAY_ASC = (a, b) -> {
        int cmp = Integer.compare(a.delayMinutes, b.delayMinutes);
        return (cmp != 0) ? cmp : a.flightNumber.compareTo(b.flightNumber);
    };

    public static final Comparator<Flight> BY_DELAY_DESC = (a, b) -> {
        int cmp = Integer.compare(b.delayMinutes, a.delayMinutes);
        return (cmp != 0) ? cmp : a.flightNumber.compareTo(b.flightNumber);
    };

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Flight)) return false;
        Flight flight = (Flight) o;
        return flightNumber.equals(flight.flightNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(flightNumber);
    }

    @Override
    public String toString() {
        return String.format("%-7s | %s -> %-4s | Dep: %-11s | Arr: %-11s | Delay: %3d min | %s",
                flightNumber, origin, destination,
                formatTime(getEffectiveDepartureMin()),
                formatTime(getEffectiveArrivalMin()),
                delayMinutes, status);
    }
}