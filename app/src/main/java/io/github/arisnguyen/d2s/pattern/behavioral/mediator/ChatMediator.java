package io.github.arisnguyen.d2s.pattern.behavioral.mediator;

import java.util.Set;

/**
 * Mediator of a chat room.
 *
 * <p><b>Problem:</b> if every user held references to every other user, joining, leaving and
 * private messaging would require N*N links and each user would need routing logic.
 *
 * <p><b>Participants:</b> mediator (this interface), {@link ChatRoomMediator} (concrete
 * mediator), {@link Participant} (colleague interface), {@link ChatUser} (concrete colleague).
 * Colleagues only know the mediator; the mediator owns membership and routing rules.
 *
 * <p><b>Do not use</b> when only two objects interact, or when colleagues should be observable
 * by arbitrary unknown listeners (use Observer): a mediator tends to become a god object if too
 * many unrelated rules are put in it.
 */
public interface ChatMediator {

    /** @throws IllegalStateException if the name is already taken in this room */
    void join(Participant participant);

    /** Removes the participant; leaving a room one is not in is a no-op. */
    void leave(Participant participant);

    /** Delivers to every other member. @throws IllegalStateException if sender is not a member */
    void broadcast(Participant sender, String text);

    /**
     * Delivers to exactly one member.
     *
     * @throws IllegalStateException    if sender is not a member
     * @throws IllegalArgumentException if the recipient is unknown or is the sender
     */
    void sendPrivate(Participant sender, String recipientName, String text);

    /** @return immutable snapshot of member names */
    Set<String> memberNames();
}
