package io.github.arisnguyen.d2s.dsa.queue.usecase;

/** Demo: a burst of tickets exceeds intake capacity but is still served in arrival order. */
public final class TicketDispatcherMain {

    private TicketDispatcherMain() {
    }

    public static void main(String[] args) {
        TicketDispatcher dispatcher = new TicketDispatcher(3);

        String[] customers = { "alice", "bob", "carol", "dave", "erin" };
        for (String customer : customers) {
            Ticket ticket = dispatcher.submit(customer, "Cannot log in");
            System.out.println("Received #" + ticket.id() + " from " + customer);
        }
        System.out.println("Waiting: " + dispatcher.waitingCount() + " (overflow " + dispatcher.overflowCount() + ")");

        String[] agents = { "agent-1", "agent-2" };
        int turn = 0;
        while (dispatcher.peekNext().isPresent()) {
            Assignment assignment = dispatcher.dispatchNext(agents[turn++ % agents.length]).orElseThrow();
            System.out.println("#" + assignment.ticket().id() + " (" + assignment.ticket().customer() + ") -> "
                    + assignment.agent());
        }
        System.out.println("Queue drained, waiting: " + dispatcher.waitingCount());
    }
}
