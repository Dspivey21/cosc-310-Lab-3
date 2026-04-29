package algorithms;

import java.util.Comparator;

/**
 * Generic binary search primitives — lower bound and upper bound — implemented
 * from scratch.
 *
 * The two bounds together let us answer a range query in O(log N) per side:
 *   first index where arr[i] >= target  =>  lowerBound(arr, target)
 *   first index where arr[i] >  target  =>  upperBound(arr, target)
 * For a closed range [start, end], the matching slice is [lowerBound(start), upperBound(end)).
 *
 * Why this design (vs. a single "find any match" search):
 *   - Real-world queries are usually range queries, not equality. Most of the
 *     interesting cycling questions ("between 9 and 10am", "above threshold X")
 *     reduce to a pair of bounds.
 *   - lower/upper bound semantics are well-defined even when there are zero
 *     matches or many matches.
 *
 * Time:  O(log N) per call.
 * Space: O(1).
 *
 * Pre-condition: the input array MUST be sorted ascending under the same
 * comparator passed to the search function. This is the caller's responsibility;
 * the implementation does not validate it.
 */
public final class BinarySearch {

    private BinarySearch() {}

    /** First index i in [0, arr.length] such that arr[i] >= target (or arr.length if none). */
    public static <T> int lowerBound(T[] arr, T target, Comparator<? super T> cmp) {
        if (arr == null) throw new IllegalArgumentException("arr must not be null");
        if (cmp == null) throw new IllegalArgumentException("cmp must not be null");
        int lo = 0, hi = arr.length;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (cmp.compare(arr[mid], target) < 0) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    /** First index i in [0, arr.length] such that arr[i] > target (or arr.length if none). */
    public static <T> int upperBound(T[] arr, T target, Comparator<? super T> cmp) {
        if (arr == null) throw new IllegalArgumentException("arr must not be null");
        if (cmp == null) throw new IllegalArgumentException("cmp must not be null");
        int lo = 0, hi = arr.length;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (cmp.compare(arr[mid], target) <= 0) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }
}
