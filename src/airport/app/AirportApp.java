package airport.app;

import airport.benchmark.SchedulerBenchmark;
import airport.data.FlightDataGenerator;
import airport.model.Flight;
import airport.service.AirportScheduler;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Scanner;

/**
 * Menu-driven console application for the Airport Flight Scheduling System.
 */
public class AirportApp {
    private static final String DEFAULT_DATASET = "data/flights_250.txt";
    private final AirportScheduler scheduler;
    private final Scanner scanner;

    public AirportApp() {
        this.scheduler = new AirportScheduler();
        this.scanner = new Scanner(System.in);
    }

    public void run() {
        loadInitialDataset();
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1": handleRegisterFlight(); break;
                case "2": handleRemoveFlight(); break;
                case "3": handleDepartureBoard(); break;
                case "4": handleArrivalBoard(); break;
                case "5": handleSearchByFlightNumber(); break;
                case "6": handleSearchByDestination(); break;
                case "7": handleTimeRangeQuery(); break;
                case "8": handleDelayFlight(); break;
                case "9": handleNextDepartures(); break;
                case "10": handleDelayReport(); break;
                case "11": handleRunwayQueueMenu(); break;
                case "12": handleRunBenchmark(); break;
                case "0":
                    System.out.println("Exiting Airport Flight Scheduling System. Goodbye!");
                    running = false;
                    break;
                default:
                    System.out.println("[Error] Invalid option. Please enter a number between 0 and 12.");
            }
        }
    }

    private void loadInitialDataset() {
        File file = new File(DEFAULT_DATASET);
        try {
            if (!file.exists()) {
                FlightDataGenerator.writeDatasetToFile(DEFAULT_DATASET, 250, 2026L);
            }
            int count = scheduler.loadFromFile(DEFAULT_DATASET);
            System.out.printf("Loaded %d flights from %s.%n", count, DEFAULT_DATASET);
        } catch (IOException e) {
            System.out.println("[Warning] Could not load dataset: " + e.getMessage());
        }
    }

    private void printMenu() {
        System.out.println("\n================ AIRPORT FLIGHT SCHEDULING SYSTEM ================");
        System.out.println("  1. Register a new flight");
        System.out.println("  2. Remove a flight");
        System.out.println("  3. View departure board (ordered by departure time)");
        System.out.println("  4. View arrival board (ordered by arrival time)");
        System.out.println("  5. Search flight by flight number");
        System.out.println("  6. Search flights by destination");
        System.out.println("  7. Find departures in a time range (BST query)");
        System.out.println("  8. Report a flight delay");
        System.out.println("  9. View next k scheduled departures (MinPQ & CustomMinHeap)");
        System.out.println(" 10. Generate delay report (average & most delayed via MaxPQ)");
        System.out.println(" 11. Runway FIFO queue operations (enqueue / dispatch / view)");
        System.out.println(" 12. Run Sorting vs. Priority Queue benchmark");
        System.out.println("  0. Exit");
        System.out.print("Select an option: ");
    }

    private void handleRegisterFlight() {
        try {
            System.out.print("Flight number (e.g., TK999): ");
            String num = scanner.nextLine().trim();
            System.out.print("Origin airport code (e.g., SKP): ");
            String origin = scanner.nextLine().trim();
            System.out.print("Destination airport code (e.g., IST): ");
            String dest = scanner.nextLine().trim();
            System.out.print("Scheduled departure time (HH:mm, e.g., 14:30): ");
            int depMin = Flight.parseTime(scanner.nextLine().trim());
            System.out.print("Flight duration in minutes (e.g., 95): ");
            int duration = Integer.parseInt(scanner.nextLine().trim());
            if (duration <= 0) {
                throw new IllegalArgumentException("Duration must be positive.");
            }
            Flight f = new Flight(num, origin, dest, depMin, depMin + duration, 0, "ON_TIME");
            if (scheduler.registerFlight(f)) {
                System.out.println("[OK] Registered: " + f);
            } else {
                System.out.println("[Error] Flight already exists: " + f.getFlightNumber());
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private void handleRemoveFlight() {
        System.out.print("Enter flight number to remove: ");
        String num = scanner.nextLine().trim();
        if (scheduler.removeFlight(num)) {
            System.out.println("[OK] Removed flight: " + num.toUpperCase());
        } else {
            System.out.println("[Error] Flight not found: " + num);
        }
    }

    private void handleDepartureBoard() {
        List<Flight> board = scheduler.getDepartureBoard();
        printFlightList("DEPARTURE BOARD (Top 25 of " + board.size() + ")", board, 25);
    }

    private void handleArrivalBoard() {
        List<Flight> board = scheduler.getArrivalBoard();
        printFlightList("ARRIVAL BOARD (Top 25 of " + board.size() + ")", board, 25);
    }

    private void handleSearchByFlightNumber() {
        System.out.print("Enter flight number: ");
        String num = scanner.nextLine().trim();
        Flight f = scheduler.findByFlightNumber(num);
        if (f == null) {
            System.out.println("[Not Found] No flight found with number: " + num);
        } else {
            System.out.println("\n" + f);
        }
    }

    private void handleSearchByDestination() {
        System.out.print("Enter destination airport code (e.g., IST, VIE, FRA): ");
        String dest = scanner.nextLine().trim();
        List<Flight> list = scheduler.findByDestination(dest);
        if (list.isEmpty()) {
            System.out.println("[Not Found] No flights found to destination: " + dest.toUpperCase());
        } else {
            printFlightList("FLIGHTS TO " + dest.toUpperCase() + " (" + list.size() + ")", list, list.size());
        }
    }

    private void handleTimeRangeQuery() {
        try {
            System.out.print("Start time (HH:mm, e.g., 14:00): ");
            int start = Flight.parseTime(scanner.nextLine().trim());
            System.out.print("End time (HH:mm, e.g., 16:00): ");
            int end = Flight.parseTime(scanner.nextLine().trim());
            List<Flight> matches = scheduler.getDeparturesInTimeRange(start, end);
            printFlightList("DEPARTURES BETWEEN " + Flight.formatTime(start)
                    + " AND " + Flight.formatTime(end) + " (" + matches.size() + ")", matches, matches.size());
        } catch (IllegalArgumentException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private void handleDelayFlight() {
        try {
            System.out.print("Enter flight number: ");
            String num = scanner.nextLine().trim();
            System.out.print("Additional delay in minutes: ");
            int mins = Integer.parseInt(scanner.nextLine().trim());
            Flight updated = scheduler.delayFlight(num, mins);
            System.out.println("[OK] Updated flight schedule:\n  " + updated);
        } catch (IllegalArgumentException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private void handleNextDepartures() {
        try {
            System.out.print("How many next departures (k)? ");
            int k = Integer.parseInt(scanner.nextLine().trim());
            List<Flight> viaCustom = scheduler.getNextDeparturesCustomHeap(k);
            printFlightList("NEXT " + k + " DEPARTURES (CustomMinHeap)", viaCustom, viaCustom.size());
        } catch (IllegalArgumentException e) {
            System.out.println("[Error] Please enter a valid non-negative integer.");
        }
    }

    private void handleDelayReport() {
        System.out.println("\n--- AIRPORT DELAY REPORT ---");
        System.out.printf("Total flights:   %d%n", scheduler.getFlightCount());
        System.out.printf("Delayed flights: %d%n", scheduler.getDelayedFlightCount());
        System.out.printf("Average delay:   %.2f minutes%n", scheduler.getAverageDelayMinutes());
        List<Flight> topDelayed = scheduler.getMostDelayedFlights(10);
        printFlightList("TOP 10 MOST DELAYED FLIGHTS (algs4 MaxPQ)", topDelayed, topDelayed.size());
    }

    private void handleRunwayQueueMenu() {
        System.out.println("\n--- RUNWAY FIFO QUEUE ---");
        System.out.println("  1. Add flight to runway queue");
        System.out.println("  2. Dispatch next flight from runway");
        System.out.println("  3. View current runway queue & departed log");
        System.out.print("Select: ");
        String sub = scanner.nextLine().trim();
        try {
            if ("1".equals(sub)) {
                System.out.print("Flight number to enqueue: ");
                String num = scanner.nextLine().trim();
                scheduler.enqueueForRunway(num);
                System.out.println("[OK] Flight " + num.toUpperCase() + " added to runway FIFO queue.");
            } else if ("2".equals(sub)) {
                Flight dispatched = scheduler.dispatchNextFromRunway();
                if (dispatched == null) {
                    System.out.println("Runway queue is currently empty.");
                } else {
                    System.out.println("[OK] Dispatched: " + dispatched);
                }
            } else if ("3".equals(sub)) {
                printFlightList("WAITING ON RUNWAY (FIFO Queue)", scheduler.getRunwayQueueSnapshot(), 50);
                printFlightList("DEPARTED LOG", scheduler.getDepartedLogSnapshot(), 50);
            } else {
                System.out.println("[Error] Invalid sub-option.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[Error] " + e.getMessage());
        }
    }

    private void handleRunBenchmark() {
        try {
            SchedulerBenchmark.runAndSave("data/benchmark_results.csv");
        } catch (IOException e) {
            System.out.println("[Error] Benchmark failed: " + e.getMessage());
        }
    }

    private void printFlightList(String title, List<Flight> flights, int maxRows) {
        System.out.println("\n--- " + title + " ---");
        if (flights.isEmpty()) {
            System.out.println("  (no flights)");
            return;
        }
        int limit = Math.min(maxRows, flights.size());
        for (int i = 0; i < limit; i++) {
            System.out.printf("  %2d. %s%n", i + 1, flights.get(i));
        }
    }

    public static void main(String[] args) {
        new AirportApp().run();
    }
}