package airport.service;

import airport.algorithm.CustomMinHeap;
import airport.model.Flight;
import edu.princeton.cs.algs4.BST;
import edu.princeton.cs.algs4.MaxPQ;
import edu.princeton.cs.algs4.Merge;
import edu.princeton.cs.algs4.MinPQ;
import edu.princeton.cs.algs4.Queue;
import edu.princeton.cs.algs4.SeparateChainingHashST;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Core airport scheduling service integrating Princeton algs4 data structures
 * (SeparateChainingHashST, BST, MinPQ, MaxPQ, Queue, Merge) with our
 * independent CustomMinHeap implementation.
 */
public class AirportScheduler {
    private final SeparateChainingHashST<String, Flight> flightsByNumber;
    private final SeparateChainingHashST<String, List<Flight>> flightsByDestination;
    private final BST<Integer, List<Flight>> departuresByTime;
    private final Queue<Flight> runwayQueue;
    private final Queue<Flight> departedLog;

    public AirportScheduler() {
        this.flightsByNumber = new SeparateChainingHashST<>();
        this.flightsByDestination = new SeparateChainingHashST<>();
        this.departuresByTime = new BST<>();
        this.runwayQueue = new Queue<>();
        this.departedLog = new Queue<>();
    }

    /**
     * Registers a new flight in all indexes (HashST and BST).
     */
    public boolean registerFlight(Flight flight) {
        if (flight == null) {
            throw new IllegalArgumentException("Flight cannot be null.");
        }
        String code = flight.getFlightNumber();
        if (flightsByNumber.contains(code)) {
            return false;
        }
        flightsByNumber.put(code, flight);

        // Index by destination
        String dest = flight.getDestination();
        List<Flight> destList = flightsByDestination.get(dest);
        if (destList == null) {
            destList = new ArrayList<>();
            flightsByDestination.put(dest, destList);
        }
        destList.add(flight);

        // Index by effective departure time in BST
        addToDepartureBST(flight);
        return true;
    }

    /**
     * Removes a flight by flight number from all indexes.
     */
    public boolean removeFlight(String rawFlightNumber) {
        String code = normalize(rawFlightNumber);
        if (code == null || !flightsByNumber.contains(code)) {
            return false;
        }
        Flight flight = flightsByNumber.get(code);
        flightsByNumber.delete(code);

        // Remove from destination index
        List<Flight> destList = flightsByDestination.get(flight.getDestination());
        if (destList != null) {
            destList.remove(flight);
            if (destList.isEmpty()) {
                flightsByDestination.delete(flight.getDestination());
            }
        }

        // Remove from BST
        removeFromDepartureBST(flight);
        return true;
    }

    /**
     * Applies a delay to an existing flight and updates its position in the BST schedule.
     */
    public Flight delayFlight(String rawFlightNumber, int additionalMinutes) {
        String code = normalize(rawFlightNumber);
        if (code == null || !flightsByNumber.contains(code)) {
            throw new IllegalArgumentException("Flight not found: " + rawFlightNumber);
        }
        if (additionalMinutes <= 0) {
            throw new IllegalArgumentException("Delay must be a positive number of minutes.");
        }
        Flight flight = flightsByNumber.get(code);
        removeFromDepartureBST(flight);
        flight.applyDelay(additionalMinutes);
        addToDepartureBST(flight);
        return flight;
    }

    public Flight findByFlightNumber(String rawFlightNumber) {
        String code = normalize(rawFlightNumber);
        return (code == null) ? null : flightsByNumber.get(code);
    }

    public List<Flight> findByDestination(String rawDestination) {
        String dest = normalize(rawDestination);
        if (dest == null || !flightsByDestination.contains(dest)) {
            return Collections.emptyList();
        }
        List<Flight> result = new ArrayList<>(flightsByDestination.get(dest));
        result.sort(Flight.BY_DEPARTURE);
        return result;
    }

    /**
     * Range query using algs4 BST: returns all flights departing between startMin and endMin (inclusive).
     */
    public List<Flight> getDeparturesInTimeRange(int startMin, int endMin) {
        if (startMin > endMin) {
            throw new IllegalArgumentException("Start time cannot be after end time.");
        }
        List<Flight> result = new ArrayList<>();
        if (departuresByTime.isEmpty()) {
            return result;
        }
        for (int depTime : departuresByTime.keys(startMin, endMin)) {
            List<Flight> bucket = departuresByTime.get(depTime);
            if (bucket != null) {
                result.addAll(bucket);
            }
        }
        result.sort(Flight.BY_DEPARTURE);
        return result;
    }

    /**
     * Returns all flights as an array.
     */
    public Flight[] getAllFlightsArray() {
        Flight[] arr = new Flight[flightsByNumber.size()];
        int i = 0;
        for (String key : flightsByNumber.keys()) {
            arr[i++] = flightsByNumber.get(key);
        }
        return arr;
    }

    public int getFlightCount() {
        return flightsByNumber.size();
    }

    /**
     * Departure board ordered by effective departure time using algs4 Merge sort.
     */
    public List<Flight> getDepartureBoard() {
        Flight[] arr = getAllFlightsArray();
        Merge.sort(arr);
        return Arrays.asList(arr);
    }

    /**
     * Arrival board ordered by effective arrival time.
     */
    public List<Flight> getArrivalBoard() {
        Flight[] arr = getAllFlightsArray();
        Arrays.sort(arr, Flight.BY_ARRIVAL);
        return Arrays.asList(arr);
    }

    /**
     * Next k departures using algs4 MinPQ.
     */
    public List<Flight> getNextDeparturesAlgs4MinPQ(int k) {
        if (k < 0) throw new IllegalArgumentException("k cannot be negative.");
        MinPQ<Flight> pq = new MinPQ<>();
        for (String key : flightsByNumber.keys()) {
            Flight f = flightsByNumber.get(key);
            if (!"DEPARTED".equals(f.getStatus())) {
                pq.insert(f);
            }
        }
        List<Flight> next = new ArrayList<>(Math.min(k, pq.size()));
        while (!pq.isEmpty() && next.size() < k) {
            next.add(pq.delMin());
        }
        return next;
    }

    /**
     * Next k departures using our independent CustomMinHeap (written from scratch).
     */
    public List<Flight> getNextDeparturesCustomHeap(int k) {
        if (k < 0) throw new IllegalArgumentException("k cannot be negative.");
        CustomMinHeap<Flight> heap = new CustomMinHeap<>(flightsByNumber.size() + 1, Flight.BY_DEPARTURE);
        for (String key : flightsByNumber.keys()) {
            Flight f = flightsByNumber.get(key);
            if (!"DEPARTED".equals(f.getStatus())) {
                heap.insert(f);
            }
        }
        List<Flight> next = new ArrayList<>(Math.min(k, heap.size()));
        while (!heap.isEmpty() && next.size() < k) {
            next.add(heap.delMin());
        }
        return next;
    }

    /**
     * Next k departures by sorting the entire schedule with algs4 Merge sort.
     */
    public List<Flight> getNextDeparturesBySorting(int k) {
        if (k < 0) throw new IllegalArgumentException("k cannot be negative.");
        List<Flight> active = new ArrayList<>();
        for (String key : flightsByNumber.keys()) {
            Flight f = flightsByNumber.get(key);
            if (!"DEPARTED".equals(f.getStatus())) {
                active.add(f);
            }
        }
        Flight[] arr = active.toArray(new Flight[0]);
        Merge.sort(arr);
        int limit = Math.min(k, arr.length);
        return Arrays.asList(Arrays.copyOfRange(arr, 0, limit));
    }

    /**
     * Reports the top-k most delayed flights using algs4 MaxPQ.
     */
    public List<Flight> getMostDelayedFlights(int k) {
        if (k < 0) throw new IllegalArgumentException("k cannot be negative.");
        MaxPQ<Flight> maxPQ = new MaxPQ<>(Flight.BY_DELAY_ASC);
        for (String key : flightsByNumber.keys()) {
            Flight f = flightsByNumber.get(key);
            if (f.getDelayMinutes() > 0) {
                maxPQ.insert(f);
            }
        }
        List<Flight> top = new ArrayList<>(Math.min(k, maxPQ.size()));
        while (!maxPQ.isEmpty() && top.size() < k) {
            top.add(maxPQ.delMax());
        }
        return top;
    }

    public double getAverageDelayMinutes() {
        if (flightsByNumber.isEmpty()) return 0.0;
        long total = 0;
        for (String key : flightsByNumber.keys()) {
            total += flightsByNumber.get(key).getDelayMinutes();
        }
        return (double) total / flightsByNumber.size();
    }

    public int getDelayedFlightCount() {
        int count = 0;
        for (String key : flightsByNumber.keys()) {
            if (flightsByNumber.get(key).getDelayMinutes() > 0) {
                count++;
            }
        }
        return count;
    }

    // --- FIFO Runway Queue Operations (algs4 Queue) ---

    public void enqueueForRunway(String rawFlightNumber) {
        Flight f = findByFlightNumber(rawFlightNumber);
        if (f == null) {
            throw new IllegalArgumentException("Flight not found: " + rawFlightNumber);
        }
        f.setStatus("BOARDING");
        runwayQueue.enqueue(f);
    }

    public Flight dispatchNextFromRunway() {
        if (runwayQueue.isEmpty()) {
            return null;
        }
        Flight f = runwayQueue.dequeue();
        f.setStatus("DEPARTED");
        departedLog.enqueue(f);
        return f;
    }

    public List<Flight> getRunwayQueueSnapshot() {
        List<Flight> list = new ArrayList<>();
        for (Flight f : runwayQueue) {
            list.add(f);
        }
        return list;
    }

    public List<Flight> getDepartedLogSnapshot() {
        List<Flight> list = new ArrayList<>();
        for (Flight f : departedLog) {
            list.add(f);
        }
        return list;
    }

    /**
     * Loads flight records from a pipe-delimited text file.
     * Format: FLIGHT|NUMBER|ORIGIN|DEST|DEP_MIN|ARR_MIN|DELAY|STATUS
     */
    public int loadFromFile(String filePath) throws IOException {
        int loaded = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                String[] parts = trimmed.split("\\|");
                if (parts.length < 8 || !"FLIGHT".equalsIgnoreCase(parts[0].trim())) continue;
                Flight f = new Flight(
                        parts[1].trim(),
                        parts[2].trim(),
                        parts[3].trim(),
                        Integer.parseInt(parts[4].trim()),
                        Integer.parseInt(parts[5].trim()),
                        Integer.parseInt(parts[6].trim()),
                        parts[7].trim()
                );
                if (registerFlight(f)) {
                    loaded++;
                }
            }
        }
        return loaded;
    }

    private void addToDepartureBST(Flight flight) {
        int dep = flight.getEffectiveDepartureMin();
        List<Flight> bucket = departuresByTime.get(dep);
        if (bucket == null) {
            bucket = new ArrayList<>();
            departuresByTime.put(dep, bucket);
        }
        bucket.add(flight);
    }

    private void removeFromDepartureBST(Flight flight) {
        int dep = flight.getEffectiveDepartureMin();
        List<Flight> bucket = departuresByTime.get(dep);
        if (bucket != null) {
            bucket.remove(flight);
            if (bucket.isEmpty()) {
                departuresByTime.delete(dep);
            }
        }
    }

    private static String normalize(String s) {
        if (s == null) return null;
        String t = s.trim().toUpperCase();
        return t.isEmpty() ? null : t;
    }
}