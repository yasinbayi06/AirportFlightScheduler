# Airport Flight Scheduling System

**Course:** Data Structures (2026/2027) — Individual Term Project (Project 6)  
**Instructor:** Asst. Prof. Dr. Afan Hasan  
**Teaching Assistants:** Lorik Limani, PhD Student; Viktorija Angelovska, MSc Student  
**Student name:** Yasin Bayi (1008483)  
**GitHub Repository:** https://github.com/yasinbayi06/AirportFlightScheduler.git

## Overview
A menu-driven Java application for managing airport flight departures, arrivals, delays, time-range queries, and FIFO runway dispatching using the Princeton `algs4` library alongside an independently implemented Binary Min-Heap (`CustomMinHeap`).

## Project Structure
- `src/airport/model/Flight.java` — Flight entity model and comparators
- `src/airport/algorithm/CustomMinHeap.java` — Independent from-scratch Binary Min-Heap priority queue
- `src/airport/service/AirportScheduler.java` — Scheduling engine (`SeparateChainingHashST`, `BST`, `MinPQ`, `MaxPQ`, `Queue`, `Merge`, `CustomMinHeap`)
- `src/airport/data/FlightDataGenerator.java` — Simulated flight dataset generator (250+ flights)
- `src/airport/benchmark/SchedulerBenchmark.java` — Sorting vs. Priority Queue benchmark (`O(N log N)` vs. `O(N + k log N)`)
- `src/airport/app/AirportApp.java` — Interactive console menu
- `test/airport/AirportSchedulerTest.java` — Automated test suite (7 test cases)
- `lib/algs4.jar` — Princeton Algorithms, 4th Edition library
- `data/` — Generated flight datasets and benchmark CSV results

## Compilation & Execution (Terminal)
```bash
# Compile
mkdir -p out
javac -cp lib/algs4.jar -d out src/airport/model/*.java src/airport/algorithm/*.java src/airport/service/*.java src/airport/data/*.java src/airport/benchmark/*.java src/airport/app/*.java test/airport/*.java

# Generate dataset (250 flights)
java -cp out;lib/algs4.jar airport.data.FlightDataGenerator

# Run interactive application
java -cp out;lib/algs4.jar airport.app.AirportApp

# Run automated test suite (7 test cases)
java -cp out;lib/algs4.jar airport.AirportSchedulerTest

# Run Sorting vs. Priority Queue benchmark
java -cp out;lib/algs4.jar airport.benchmark.SchedulerBenchmark