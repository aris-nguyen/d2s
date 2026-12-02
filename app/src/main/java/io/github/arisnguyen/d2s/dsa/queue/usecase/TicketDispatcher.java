package io.github.arisnguyen.d2s.dsa.queue.usecase;

import java.util.Objects;
import java.util.Optional;

import io.github.arisnguyen.d2s.dsa.queue.CircularArrayQueue;
import io.github.arisnguyen.d2s.dsa.queue.LinkedListQueue;
import io.github.arisnguyen.d2s.dsa.queue.QueueADT;

/**
 * First-come-first-served support-ticket dispatcher (the same shape fits a
 * print spooler or any job intake).
 *
 * <p>
 * <b>Why queues:</b> fairness demands that the customer who waited longest is
 * served first, i.e. FIFO. Two queues cooperate:
 * <ul>
 * <li>a bounded {@link CircularArrayQueue} "intake" that agents pull from -
 * fixed memory, O(1) with no shifting or allocation;</li>
 * <li>an unbounded {@link LinkedListQueue} "overflow" that absorbs spikes
 * beyond the intake capacity so no customer is turned away.</li>
 * </ul>
 * Tickets only enter overflow when intake is full, and overflow is drained into
 * intake as slots free up, so global arrival order is preserved.
 *
 * <p>
 * <b>Complexity:</b> {@code submit}, {@code dispatchNext}, {@code peekNext},
 * {@code waitingCount}: O(1).
 */
public final class TicketDispatcher {

    private final CircularArrayQueue<Ticket> intakeRing;
    private final QueueADT<Ticket> overflow = new LinkedListQueue<>();
    private long nextId = 1;

    /**
     * @param intakeCapacity tickets agents can see/pull at once, at least 1
     */
    public TicketDispatcher(int intakeCapacity) {
        this.intakeRing = new CircularArrayQueue<>(intakeCapacity);
    }

    /**
     * Registers a new ticket at the back of the line.
     *
     * @return the stored ticket, carrying its arrival id
     */
    public Ticket submit(String customer, String subject) {
        Ticket ticket = new Ticket(nextId, customer, subject);
        // fast path needs room in intake AND nobody waiting ahead in overflow
        if (!overflow.isEmpty() || !intakeRing.offer(ticket)) {
            overflow.enQueue(ticket);
        }
        nextId++;
        return ticket;
    }

    /**
     * Gives the longest-waiting ticket to {@code agent}.
     *
     * @return the assignment, or empty when no ticket is waiting
     */
    public Optional<Assignment> dispatchNext(String agent) {
        Objects.requireNonNull(agent, "agent must not be null");
        if (intakeRing.isEmpty()) {
            return Optional.empty();
        }
        Assignment assignment = new Assignment(intakeRing.deQueue(), agent);
        refillIntake();
        return Optional.of(assignment);
    }

    /** The ticket that would be dispatched next, without removing it. */
    public Optional<Ticket> peekNext() {
        return intakeRing.isEmpty() ? Optional.empty() : Optional.of(intakeRing.peek());
    }

    /** Tickets waiting in total (intake plus overflow). */
    public int waitingCount() {
        return intakeRing.size() + overflow.size();
    }

    /** Tickets that spilled past the intake capacity. */
    public int overflowCount() {
        return overflow.size();
    }

    private void refillIntake() {
        while (!overflow.isEmpty() && !intakeRing.isFull()) {
            intakeRing.enQueue(overflow.deQueue());
        }
    }
}
