package airport.data;

import airport.model.Flight;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Random;

/**
 * Generates simulated flight datasets (default: 250 flights) and
 * arbitrary-size flight arrays for algorithm performance benchmarks.
 */
public class FlightDataGenerator {
    private static final String[] AIRLINES = {"TK", "LH", "OS", "W6", "PC", "BA", "AF", "LX", "QR", "EK"};
    private static final String ORIGIN = "SKP";
    private static final String[] DESTINATIONS = {
            "IST", "SAW", "VIE", "FRA", "MUC", "ZRH", "LHR", "CDG",
            "FCO", "AMS", "BER", "ATH", "BEG", "ZAG", "SOF", "DOH", "DXB", "AYT"
    };

    /**
     * Generates an array of n simulated flights using a fixed seed for reproducibility.
     */
    public static Flight[] generateFlightsArray(int n, long seed) {
        Random rng = new Random(seed);
        Flight[] flights = new Flight[n];

        for (int i = 0; i < n; i++) {
            String airline = AIRLINES[rng.nextInt(AIRLINES.length)];
            String flightNum = String.format("%s%04d", airline, 100 + i);
            String dest = DESTINATIONS[rng.nextInt(DESTINATIONS.length)];

            // Scheduled departure between 00:00 (0) and 23:55 (1435)
            int depMin = rng.nextInt(288) * 5;
            int duration = 60 + rng.nextInt(210); // 1h to 4.5h
            int arrMin = depMin + duration;

            // ~30% of flights have a delay between 10 and 180 minutes
            int delay = 0;
            String status = "ON_TIME";
            if (rng.nextDouble() < 0.30) {
                delay = 10 + rng.nextInt(171);
                status = "DELAYED";
            }

            flights[i] = new Flight(flightNum, ORIGIN, dest, depMin, arrMin, delay, status);
        }
        return flights;
    }

    /**
     * Writes n simulated flights to a text file.
     */
    public static void writeDatasetToFile(String outputPath, int count, long seed) throws IOException {
        File file = new File(outputPath);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        Flight[] flights = generateFlightsArray(count, seed);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("# Simulated Airport Flight Dataset (" + count + " flights)\n");
            writer.write("# Format: FLIGHT|NUMBER|ORIGIN|DEST|DEP_MIN|ARR_MIN|DELAY|STATUS\n");
            for (Flight f : flights) {
                writer.write(String.format("FLIGHT|%s|%s|%s|%d|%d|%d|%s%n",
                        f.getFlightNumber(),
                        f.getOrigin(),
                        f.getDestination(),
                        f.getScheduledDepartureMin(),
                        f.getScheduledArrivalMin(),
                        f.getDelayMinutes(),
                        f.getStatus()));
            }
        }
    }

    public static void main(String[] args) throws IOException {
        writeDatasetToFile("data/flights_250.txt", 250, 2026L);
        System.out.println("Generated data/flights_250.txt with 250 simulated flights.");
    }
}