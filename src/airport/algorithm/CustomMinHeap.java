package airport.algorithm;

import java.util.Comparator;
import java.util.NoSuchElementException;

/**
 * Independent, from-scratch Binary Min-Heap priority queue implementation.
 * Does NOT use algs4.MinPQ or java.util.PriorityQueue.
 */
public class CustomMinHeap<T> {
    private T[] heap;
    private int size;
    private final Comparator<T> comparator;

    @SuppressWarnings("unchecked")
    public CustomMinHeap(int initialCapacity, Comparator<T> comparator) {
        int cap = Math.max(4, initialCapacity);
        this.heap = (T[]) new Object[cap + 1]; // 1-indexed heap
        this.size = 0;
        this.comparator = comparator;
    }

    public CustomMinHeap(Comparator<T> comparator) {
        this(16, comparator);
    }

    public CustomMinHeap() {
        this(16, null);
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public T min() {
        if (isEmpty()) {
            throw new NoSuchElementException("Priority queue underflow.");
        }
        return heap[1];
    }

    public void insert(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Cannot insert null item.");
        }
        if (size == heap.length - 1) {
            resize(2 * heap.length);
        }
        heap[++size] = item;
        swim(size);
    }

    public T delMin() {
        if (isEmpty()) {
            throw new NoSuchElementException("Priority queue underflow.");
        }
        T minItem = heap[1];
        exch(1, size--);
        sink(1);
        heap[size + 1] = null; // avoid loitering
        if (size > 0 && size == (heap.length - 1) / 4) {
            resize(heap.length / 2);
        }
        return minItem;
    }

    private void swim(int k) {
        while (k > 1 && greater(k / 2, k)) {
            exch(k, k / 2);
            k = k / 2;
        }
    }

    private void sink(int k) {
        while (2 * k <= size) {
            int j = 2 * k;
            if (j < size && greater(j, j + 1)) {
                j++;
            }
            if (!greater(k, j)) {
                break;
            }
            exch(k, j);
            k = j;
        }
    }

    @SuppressWarnings("unchecked")
    private boolean greater(int i, int j) {
        if (comparator == null) {
            return ((Comparable<T>) heap[i]).compareTo(heap[j]) > 0;
        }
        return comparator.compare(heap[i], heap[j]) > 0;
    }

    private void exch(int i, int j) {
        T tmp = heap[i];
        heap[i] = heap[j];
        heap[j] = tmp;
    }

    @SuppressWarnings("unchecked")
    private void resize(int newCapacity) {
        T[] temp = (T[]) new Object[newCapacity];
        for (int i = 1; i <= size; i++) {
            temp[i] = heap[i];
        }
        heap = temp;
    }
}