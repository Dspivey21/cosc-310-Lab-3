package algorithms;

import java.util.Comparator;

/**
 * Generic top-down merge sort, implemented from scratch (no Arrays.sort,
 * no Collections.sort, no library helpers).
 *
 * Why merge sort:
 *   - Guaranteed O(N log N) worst case (quick sort degrades to O(N^2) on
 *     adversarial input; heap sort matches O(N log N) but has worse cache
 *     behavior and is not stable).
 *   - Stable: equal elements keep their relative order. That matters when
 *     we sort track points by timestamp — duplicate-second ties stay in
 *     recording order.
 *   - Predictable memory pattern: one O(N) auxiliary buffer, no recursion
 *     stack worse than O(log N).
 *
 * Time:  O(N log N) in all cases.
 * Space: O(N) auxiliary array, plus O(log N) recursion stack.
 */
public final class MergeSort {

    private MergeSort() {}

    public static <T> void sort(T[] arr, Comparator<? super T> cmp) {
        if (arr == null) throw new IllegalArgumentException("arr must not be null");
        if (cmp == null) throw new IllegalArgumentException("cmp must not be null");
        if (arr.length < 2) return;

        @SuppressWarnings("unchecked")
        T[] aux = (T[]) new Object[arr.length];
        mergeSort(arr, aux, 0, arr.length - 1, cmp);
    }

    private static <T> void mergeSort(T[] arr, T[] aux, int lo, int hi, Comparator<? super T> cmp) {
        if (lo >= hi) return;
        int mid = lo + (hi - lo) / 2;
        mergeSort(arr, aux, lo, mid, cmp);
        mergeSort(arr, aux, mid + 1, hi, cmp);
        merge(arr, aux, lo, mid, hi, cmp);
    }

    private static <T> void merge(T[] arr, T[] aux, int lo, int mid, int hi, Comparator<? super T> cmp) {
        for (int k = lo; k <= hi; k++) aux[k] = arr[k];

        int i = lo, j = mid + 1;
        for (int k = lo; k <= hi; k++) {
            if (i > mid)              arr[k] = aux[j++];
            else if (j > hi)          arr[k] = aux[i++];
            else if (cmp.compare(aux[j], aux[i]) < 0) arr[k] = aux[j++];
            else                      arr[k] = aux[i++];
        }
    }
}
