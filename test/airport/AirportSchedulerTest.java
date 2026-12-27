package airport;

import airport.data.FlightDataGenerator;
import airport.model.Flight;
import airport.service.AirportScheduler;

import java.io.IOException;
import java.util.List;

/**
 * Automated test suite (7 test cases) covering normal operations,
 * BST range queries, delay updates, algorithm consistency, and edge cases.
 */
public class AirportSchedulerTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) throw new AssertionError("Assertion failed: " + msg);
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if ((expected == null && actual != null) || (expected != null && !expected.equals(actual))) {
            throw new AssertionError(msg + " | expected=" + expected + ", actual=" + actual);
        }
    }

    private static void runTest(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + t.getMessage());
        }
    }

    public static void main(String[] args) throws IOException {
        FlightDataGenerator.writeDatasetToFile("data/flights_250.txt", 250, 2026L);

        System.out.println("============================================================");
        System.out.println("  AIRPORT FLIGHT SCHEDULING SYSTEM - AUTOMATED TEST SUITE");
        System.out.println("============================================================");

        // TC-1: Load 250-flight dataset
        runTest("TC1_LoadDefault250FlightDataset", () -> {
            AirportScheduler s = new AirportScheduler();
            try {
                int loaded = s.loadFromFile("data/flights_250.txt");
                assertEquals(250, loaded, "Should load 250 flights");
                assertEquals(250, s.getFlightCount(), "Flight count should be 250");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        // TC-2: Register, search, and remove flight
        runTest("TC2_RegisterSearchAndRemoveFlight", () -> {
            AirportScheduler s = new AirportScheduler();
            Flight f = new Flight("TK101", "SKP", "IST", 600, 690, 0, "ON_TIME");
            assertTrue(s.registerFlight(f), "Should register TK101");
            assertEquals(f, s.findByFlightNumber("tk101"), "Case-insensitive lookup by number");
            assertEquals(1, s.findByDestination("IST").size(), "Lookup by destination");
            assertTrue(s.removeFlight("TK101"), "Should remove TK101");
            assertEquals(null, s.findByFlightNumber("TK101"), "Removed flight should be null");
            assertEquals(0, s.findByDestination("IST").size(), "Destination list should be empty");
        });

        // TC-3: Delay updates flight order and BST range query
        runTest("TC3_DelayReschedulesFlightAndUpdatesBST", () -> {
            AirportScheduler s = new AirportScheduler();
            s.registerFlight(new Flight("LH100", "SKP", "FRA", 480, 620, 0, "ON_TIME")); // 08:00
            s.registerFlight(new Flight("OS200", "SKP", "VIE", 540, 630, 0, "ON_TIME")); // 09:00

            s.delayFlight("LH100", 90); // 08:00 -> 09:30 (570)
            List<Flight> next = s.getNextDeparturesCustomHeap(2);
            assertEquals("OS200", next.get(0).getFlightNumber(), "OS200 (09:00) should now depart first");
            assertEquals("LH100", next.get(1).getFlightNumber(), "Delayed LH100 (09:30) should depart second");

            List<Flight> range = s.getDeparturesInTimeRange(540, 600); // 09:00 - 10:00
            assertEquals(2, range.size(), "BST range 09:00-10:00 should include both flights");
        });

        // TC-4: Consistency across MergeSort, algs4 MinPQ, and CustomMinHeap
        runTest("TC4_NextKDeparturesConsistencyAcrossAlgorithms", () -> {
            AirportScheduler s = new AirportScheduler();
            try {
                s.loadFromFile("data/flights_250.txt");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            List<Flight> bySort = s.getNextDeparturesBySorting(10);
            List<Flight> byAlgs4 = s.getNextDeparturesAlgs4MinPQ(10);
            List<Flight> byCustom = s.getNextDeparturesCustomHeap(10);

            assertEquals(10, bySort.size(), "Sort should return 10 flights");
            assertEquals(bySort, byAlgs4, "algs4 MinPQ must match MergeSort order");
            assertEquals(bySort, byCustom, "CustomMinHeap must match MergeSort order");
        });

        // TC-5: Most delayed flights via MaxPQ
        runTest("TC5_MostDelayedFlightsMaxPQ", () -> {
            AirportScheduler s = new AirportScheduler();
            s.registerFlight(new Flight("TK1", "SKP", "IST", 500, 600, 20, "DELAYED"));
            s.registerFlight(new Flight("TK2", "SKP", "IST", 510, 610, 120, "DELAYED"));
            s.registerFlight(new Flight("TK3", "SKP", "IST", 520, 620, 45, "DELAYED"));
            s.registerFlight(new Flight("TK4", "SKP", "IST", 530, 630, 0, "ON_TIME"));

            List<Flight> top = s.getMostDelayedFlights(2);
            assertEquals(2, top.size(), "Should return top 2 delayed flights");
            assertEquals("TK2", top.get(0).getFlightNumber(), "Highest delay (120m) first");
            assertEquals("TK3", top.get(1).getFlightNumber(), "Second highest delay (45m) second");
        });

        // TC-6: FIFO Runway Queue and departed log
        runTest("TC6_RunwayFIFOQueueOrdering", () -> {
            AirportScheduler s = new AirportScheduler();
            s.registerFlight(new Flight("W610", "SKP", "BER", 700, 840, 0, "ON_TIME"));
            s.registerFlight(new Flight("W620", "SKP", "AMS", 710, 880, 0, "ON_TIME"));

            s.enqueueForRunway("W610");
            s.enqueueForRunway("W620");
            Flight first = s.dispatchNextFromRunway();
            assertEquals("W610", first.getFlightNumber(), "FIFO queue must dispatch W610 first");
            assertEquals("DEPARTED", first.getStatus(), "Status should update to DEPARTED");
            assertEquals(1, s.getRunwayQueueSnapshot().size(), "1 flight should remain waiting");
            assertEquals(1, s.getDepartedLogSnapshot().size(), "1 flight should be in departed log");
        });

        // TC-7: Edge cases, duplicates, unknown flights, empty scheduler
        runTest("TC7_EdgeCasesAndInputValidation", () -> {
            AirportScheduler empty = new AirportScheduler();
            assertEquals(0, empty.getNextDeparturesCustomHeap(5).size(), "Empty scheduler returns 0");
            assertEquals(0.0, empty.getAverageDelayMinutes(), "Empty average delay is 0.0");
            assertTrue(!empty.removeFlight("UNKNOWN"), "Removing unknown flight returns false");

            boolean caughtBlank = false;
            try {
                new Flight("  ", "SKP", "IST", 500, 600, 0, "ON_TIME");
            } catch (IllegalArgumentException e) {
                caughtBlank = true;
            }
            assertTrue(caughtBlank, "Blank flight number must throw IllegalArgumentException");

            empty.registerFlight(new Flight("BA10", "SKP", "LHR", 600, 780, 0, "ON_TIME"));
            assertTrue(!empty.registerFlight(new Flight("ba10", "SKP", "LHR", 600, 780, 0, "ON_TIME")),
                    "Duplicate flight number must be rejected");
        });

        System.out.println("============================================================");
        System.out.printf("  TEST SUMMARY: %d passed, %d failed (Total: %d)%n",
                passed, failed, passed + failed);
        System.out.println("============================================================");
        if (failed > 0) System.exit(1);
    }
}