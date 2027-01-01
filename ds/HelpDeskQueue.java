package campusnav.ds;
import java.util.ArrayList;

public class HelpDeskQueue<T> {
    private static class Node<T> {
        T value;
        Node<T> next;
        Node(T value) { this.value = value; }
    }

    private Node<T> front, rear;
    private int size;

    public void enqueue(T value) {
        Node<T> n = new Node<>(value);
        if (rear == null) {
            front = rear = n;
        } else {
            rear.next = n;
            rear = n;
        }
        size++;
    }

    public T dequeue() {
        if (front == null) throw new IllegalStateException("Queue is empty");
        T v = front.value;
        front = front.next;
        if (front == null) rear = null;
        size--;
        return v;
    }

    public T peek() {
        return front == null ? null : front.value;
    }

    public boolean isEmpty() { return size == 0; }

    public int size() { return size; }

    public ArrayList<T> toList() {
        ArrayList<T> out = new ArrayList<>();
        for (Node<T> n = front; n != null; n = n.next) out.add(n.value);
        return out;
    }
}
