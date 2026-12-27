package airport.benchmark;

import airport.algorithm.CustomMinHeap;
import airport.data.FlightDataGenerator;
import airport.model.Flight;
import edu.princeton.cs.algs4.Merge;
import edu.princeton.cs.algs4.MinPQ;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;

/**
 * Benchmarks obtaining the next k departures using:
 *  (a) Sorting the entire schedule with algs4 Merge.sort -> O(N log N)
 *  (b) algs4 MinPQ (bottom-up heapify + k delMin)        -> O(N + k log N)
 *  (c) Independent CustomMinHeap (from scratch)          -> O(N log N) / O(N + k log N)
 */
public class SchedulerBenchmark {
    private static final int WARMUP_RUNS = 3;
    private static final int MEASURED_RUNS = 10;

    public static void runAndSave(String csvPath) throws IOException {
        int[] sizes = {500, 2000, 10000, 50000, 100000};
        int[] kValues = {5, 25, 100};

        File outFile = new File(csvPath);
        if (outFile.getParentFile() != null) {
            outFile.getParentFile().mkdirs();
        }

        System.out.println("==========================================================================================");
        System.out.println("  BENCHMARK: Next k Departures — Merge Sort vs. algs4 MinPQ vs. CustomMinHeap");
        System.out.println("==========================================================================================");
        System.out.printf("%-10s %-6s %-15s %-15s %-15s %-14s%n",
                "N", "k", "MergeSort(ms)", "algs4 MinPQ(ms)", "CustomHeap(ms)", "Speedup(S/PQ)");
        System.out.println("------------------------------------------------------------------------------------------");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outFile))) {
            writer.write("N,k,merge_sort_ms,algs4_minpq_ms,custom_heap_ms,speedup_sort_over_pq\n");

            for (int n : sizes) {
                Flight[] base = FlightDataGenerator.generateFlightsArray(n, 42L + n);

                for (int k : kValues) {
                    // Warm-up JIT
                    for (int w = 0; w < WARMUP_RUNS; w++) {
                        nextKByMergeSort(base, k);
                        nextKByAlgs4MinPQ(base, k);
                        nextKByCustomHeap(base, k);
                    }

                    // 1. Measure full Merge.sort
                    long sortNs = 0;
                    for (int r = 0; r < MEASURED_RUNS; r++) {
                        long t1 = System.nanoTime();
                        nextKByMergeSort(base, k);
                        long t2 = System.nanoTime();
                        sortNs += (t2 - t1);
                    }
                    double sortMs = (sortNs / (double) MEASURED_RUNS) / 1_000_000.0;

                    // 2. Measure algs4 MinPQ
                    long pqNs = 0;
                    for (int r = 0; r < MEASURED_RUNS; r++) {
                        long t1 = System.nanoTime();
                        nextKByAlgs4MinPQ(base, k);
                        long t2 = System.nanoTime();
                        pqNs += (t2 - t1);
                    }
                    double pqMs = (pqNs / (double) MEASURED_RUNS) / 1_000_000.0;

                    // 3. Measure CustomMinHeap
                    long customNs = 0;
                    for (int r = 0; r < MEASURED_RUNS; r++) {
                        long t1 = System.nanoTime();
                        nextKByCustomHeap(base, k);
                        long t2 = System.nanoTime();
                        customNs += (t2 - t1);
                    }
                    double customMs = (customNs / (double) MEASURED_RUNS) / 1_000_000.0;

                    double speedup = (pqMs > 0) ? (sortMs / pqMs) : 1.0;

                    System.out.printf("%-10d %-6d %-15.4f %-15.4f %-15.4f %-13.2fx%n",
                            n, k, sortMs, pqMs, customMs, speedup);
                    writer.write(String.format("%d,%d,%.6f,%.6f,%.6f,%.4f%n",
                            n, k, sortMs, pqMs, customMs, speedup));
                }
            }
        }
        System.out.println("==========================================================================================");
        System.out.println("Benchmark results saved to: " + csvPath);
    }

    private static Flight[] nextKByMergeSort(Flight[] source, int k) {
        Flight[] copy = Arrays.copyOf(source, source.length);
        Merge.sort(copy);
        return Arrays.copyOf(copy, Math.min(k, copy.length));
    }

    private static Flight[] nextKByAlgs4MinPQ(Flight[] source, int k) {
        MinPQ<Flight> pq = new MinPQ<>(source); // O(N) bottom-up heapify
        int limit = Math.min(k, pq.size());
        Flight[] result = new Flight[limit];
        for (int i = 0; i < limit; i++) {
            result[i] = pq.delMin(); // O(log N) each
        }
        return result;
    }

    private static Flight[] nextKByCustomHeap(Flight[] source, int k) {
        CustomMinHeap<Flight> heap = new CustomMinHeap<>(source.length + 1, Flight.BY_DEPARTURE);
        for (Flight f : source) {
            heap.insert(f);
        }
        int limit = Math.min(k, heap.size());
        Flight[] result = new Flight[limit];
        for (int i = 0; i < limit; i++) {
            result[i] = heap.delMin();
        }
        return result;
    }

    public static void main(String[] args) throws IOException {
        runAndSave("data/benchmark_results.csv");
    }
}