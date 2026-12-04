/** An operated show that completes a round even when no visitors are waiting. */
public final class Show extends Attraction {

    /**
     * Creates a show with no assigned operator.
     * @param id nonempty identifier; person IDs must contain digits only
     * @param name required name
     * @param capacity positive maximum visitors per round
     * @throws IllegalArgumentException if required information is invalid
     */
    public Show(String id, String name, int capacity) {
        super(id, name, capacity);
    }

    /**
     * Supplies the facility-specific condition; the shared run method checks the operator.
     * @return reason for refusing the round, or null if allowed
     */
    @Override
    protected String rejectionReason() {
        return null;
    }
}
