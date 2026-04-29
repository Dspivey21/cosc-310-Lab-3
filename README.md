# Lab 3 — Sorting & Searching a Week of Cycling Data

**Author:** Dylan Spivey
**Course:** COSC 310 — Advanced Java
**Date:** April 29, 2026

![Bike loop](bikeloopimage.png)

A from-scratch Java analysis of ~224,000 GPS track points exported from a
Garmin cycling computer. Two analytical questions, two hand-written algorithms,
no external dependencies.

## The two problems

1. **(Sort)** What were the top 10 steepest climbing segments of the week?
   Each segment is a non-overlapping ~50m chunk of riding; the gradient is
   `rise / run × 100%`.
2. **(Search)** Given an arbitrary UTC time window, which track points fall
   inside it? Useful for "show me everything that happened between 2:25 and
   2:27pm."

Full problem framing is in [PROPOSAL.md](PROPOSAL.md).

## Layout

```
trackpoint/    TrackPoint record + hand-written JsonParser
algorithms/    MergeSort + BinarySearch (lower/upper bound), both from scratch
analysis/      RideAnalyzer — entry point, runs both questions
day1.json … day4.json   Source data, ~224k records combined
PROPOSAL.md    Part 1 deliverable
benchmark_output.txt    Captured stdout from the run shown below
```

## Build & run

From the project root (Java 21+, Eclipse Adoptium 21.0.10.7 here):

```
javac -d out trackpoint/*.java algorithms/*.java analysis/*.java
java -cp out analysis.RideAnalyzer
```

The default run answers both questions and uses a 2-minute window centred on
the steepest climb for the search demo. To query a custom window, pass two
ISO-8601 UTC timestamps:

```
java -cp out analysis.RideAnalyzer 2026-03-09T13:00:00Z 2026-03-09T13:05:00Z
```

## Algorithm choices and complexity

| Algorithm | Where it's used | Time | Space |
|---|---|---|---|
| **Merge Sort** (hand-written, generic with `Comparator`) | Q1: rank ~11.5k climbing segments by gradient. Q2: pre-sort all ~224k records by timestamp before binary search. | `O(N log N)` worst case, best case, average — guaranteed | `O(N)` auxiliary array, `O(log N)` recursion stack |
| **Binary Search** — `lowerBound` + `upperBound` (hand-written, generic with `Comparator`) | Q2: locate the start and end of the matching window in the time-sorted record array. | `O(log N)` per call | `O(1)` |

**Why Merge Sort over Quick Sort or Heap Sort?**

- **Stability matters here.** When we sort 224k records by Garmin timestamp,
  many records share the same one-second timestamp. Merge sort preserves
  recording order among ties so the search results stay coherent. Quick sort
  is not stable; heap sort is also not stable.
- **Worst-case guarantee.** Quick sort can degrade to `O(N^2)` on
  adversarial input. We don't get to pick the order the rider's Garmin
  exported its records, so a guaranteed `O(N log N)` is worth the extra `O(N)`
  auxiliary memory.
- **Predictable memory pattern.** A single auxiliary array, sequential reads
  and writes during merges. Heap sort's repeated sift-down jumps around the
  array and is harder for the CPU prefetcher to follow.

**Why two-bound binary search instead of "find any match"?**

The interesting cycling questions are range queries, not equality queries. A
single binary search that returns "any matching index" doesn't tell you how
many matches there are or where they begin and end. Lower-bound + upper-bound
gives the matching half-open interval `[lo, hi)` directly, in `O(log N)` per
side, regardless of whether the window contains zero matches or thousands.

**Total cost summary:**
- Q1: `O(N)` segment build + `O(M log M)` sort, where `N ≈ 224k` records and
  `M ≈ 11.5k` segments. Dominant term: the segment-list sort. Measured at
  ~5 ms on this machine.
- Q2: `O(N log N)` one-time sort, then `O(log N)` per query. Measured at
  ~120 ms for the sort and ~700 µs for the two-bound search.

## From-scratch JSON parser

`trackpoint/JsonParser.java` is a small recursive-descent parser scoped to the
exact shape of this dataset (top-level array of fixed-arity records, with one
quirk: some radar entries are single-element sentinels like `[-1]` meaning
"radar active, no car detected" — those are dropped during parsing). It walks
the input as a `char[]` once with a single index pointer, so total parsing
work is `O(input bytes)` and there are no external library dependencies, in
keeping with the no-deps pattern from Lab 2.

## Sample output

A real run on this machine, captured verbatim into
[benchmark_output.txt](benchmark_output.txt):

```
  day1: 54,985 records
  day2: 62,325 records
  day3: 68,952 records
  day4: 37,721 records
Loaded 223,983 track points across 4 days.

=== Q1 (Sort) -- Top 10 steepest climbing segments of the week ===
  Built 11,521 non-overlapping climbing segments (positive gradient, ~50m long).
  MergeSort on 11,521 segments: 5 ms.

  rank UTC time (segment end) grade%    rise(m)   run(m)    lat          lon
  1    2026-03-08T20:26:07Z   15.96     8.60      53.90     38.295050    -75.152170
  2    2026-03-10T20:58:42Z   15.42     8.00      51.87     38.014830    -77.171400
  3    2026-03-10T06:43:39Z   15.08     7.60      50.40     39.209360    -77.346210
  4    2026-03-08T07:14:17Z   13.72     7.80      56.86     36.975220    -76.924130
  5    2026-03-09T21:03:33Z   12.30     6.20      50.42     39.226060    -76.867500
  6    2026-03-08T07:16:22Z   12.20     6.80      55.75     36.970180    -76.916750
  7    2026-03-10T10:25:19Z   11.91     6.20      52.04     38.936690    -77.313050
  8    2026-03-09T05:32:37Z   11.85     6.40      54.02     38.400370    -75.061280
  9    2026-03-10T06:29:28Z   11.84     6.00      50.66     39.179110    -77.301550
  10   2026-03-10T15:15:52Z   11.79     6.00      50.91     38.639080    -76.633780

=== Q2 (Search) -- Track points inside a UTC time window ===
  MergeSort on 223,983 records by timestamp: 119 ms.
  No CLI args supplied; defaulting to a 2-minute window around the #1 climb from Q1.
  Window: 2026-03-08T20:25:07Z ... 2026-03-08T20:27:07Z
  BinarySearch (lower+upper bound): 121 matches in 699 us.

  First 10 matches (of 121):
  #    UTC time               speed(m/s) speed(kph) alt(m)    hr        lat          lon
  1    2026-03-08T20:25:07Z   5.253     18.91     6.2       106       38.291090    -75.151240
  2    2026-03-08T20:25:08Z   6.671     24.02     6.2       108       38.291160    -75.151260
  3    2026-03-08T20:25:09Z   6.979     25.12     6.2       107       38.291220    -75.151270
  4    2026-03-08T20:25:10Z   7.119     25.63     6.0       106       38.291290    -75.151290
  5    2026-03-08T20:25:11Z   7.278     26.20     6.2       107       38.291370    -75.151300
  6    2026-03-08T20:25:12Z   7.418     26.70     6.2       108       38.291440    -75.151310
  7    2026-03-08T20:25:13Z   7.259     26.13     6.4       109       38.291510    -75.151310
  8    2026-03-08T20:25:14Z   6.961     25.06     6.4       109       38.291580    -75.151320
  9    2026-03-08T20:25:15Z   7.073     25.46     6.6       108       38.291640    -75.151330
  10   2026-03-08T20:25:16Z   7.166     25.80     6.6       107       38.291710    -75.151340
```

## Reading the results

The #1 climb is a 53.9m segment with 8.6m of rise — a 16% gradient, which is
a real "ouch" stretch of road. Plugging the lat/lon into a map confirms
it's a steep coastal hill on the Eastern Shore. The Q2 default window is
the two minutes leading into that climb's summit: speeds 18–27 kph, heart
rate 106–109 bpm, altitude rising from 6m, all consistent with a rider
ramping up effort just before the steep pitch begins.
