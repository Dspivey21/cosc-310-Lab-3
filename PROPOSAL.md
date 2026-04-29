# Lab 3 — Problem Proposal

**Author:** Dylan Spivey
**Course:** COSC 310 — Advanced Java
**Date:** April 29, 2026

## Dataset

A week of cycling GPS track points exported from a Garmin head unit, split
across four JSON files (`day1.json` ... `day4.json`). Each file is a top-level
JSON array of records; each record is an 11-element array containing a Garmin
timestamp, cumulative distance, heart rate, speed, altitude, lat/lon, power,
cadence, temperature, and a nested radar array. Combined record count is
roughly 224,000.

## Question 1 — Sort

> **What were the top 10 steepest climbing segments of the week?**

A "segment" is defined as a contiguous, non-overlapping ~50m chunk of riding
within a single day. For each segment we compute the gradient as
`rise / run × 100%`, where `rise` is the altitude change between the start and
end track points and `run` is the horizontal distance covered. Segments with a
non-positive rise are dropped (those are descents or flats, not climbs).

**Why 50m and not single-record deltas:** consecutive records are spaced about
one second apart, which corresponds to ~5m of distance at typical riding speed.
A Garmin barometric altimeter has roughly ±2m of relative noise, so a one-second
delta is dominated by sensor jitter — gradients computed at that resolution
produce nonsense top-10s (the first run with a 5m threshold returned a 129%
"climb" that was clearly a GPS spike). Aggregating over 50m smooths the noise
floor enough that the surviving steep segments are real road gradients.

**Algorithmic approach:** build the segment list with a single linear scan
(two-pointer walk; O(N) work), sort the resulting list of segments in
descending gradient order using a hand-written **Merge Sort**, then print the
top 10.

## Question 2 — Search

> **Given an arbitrary UTC time window, which track points fall inside it?**

This is the workhorse query for any post-ride analysis tool: "show me what was
happening between 2:25pm and 2:30pm." We want it to be instant even though the
combined dataset has ~224k points and a real archive could have orders of
magnitude more.

**Algorithmic approach:** sort the full record array by Garmin timestamp once
(again with hand-written Merge Sort), then answer each query with two
hand-written **Binary Search** calls — `lowerBound(start)` to find the first
in-range index, `upperBound(end)` to find one past the last. The matching
slice is `[lowerBound, upperBound)`. After the one-time sort, every query
runs in `O(log N)` regardless of how many points the window covers.

## Scope check

- Both questions are answerable with the supplied dataset and require no
  external data sources.
- Both map cleanly onto the lab's "one advanced sort + one efficient search"
  requirement, with the sort doing real work in both questions.
- Total expected effort fits comfortably inside the 60–75 minute Part 2
  budget: the JSON parser, two algorithms, and the analyzer driver are each
  small enough to write and test in one sitting.
