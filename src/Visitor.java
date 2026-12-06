import java.util.Comparator;

/** A visitor with a ticket type; identity uses ID while natural order uses age and ID. */
public final class Visitor extends Person implements Comparable<Visitor> {

    /** Natural age order, then ID to retain different visitors of the same age. */
    public static final Comparator<Visitor> BY_AGE = Comparator.naturalOrder();

    /** Name order, then ticket type only when names match. */
    public static final Comparator<Visitor> BY_NAME_AND_TICKET = Comparator.comparing(Visitor::getName).thenComparing(Visitor::getTicketType);

    private String ticketType;

    /**
     * Creates a visitor with a required ticket type.
     * @param id nonempty identifier; person IDs must contain digits only
     * @param name required name
     * @param age age from 0 to 120
     * @param ticketType required ticket type
     * @throws IllegalArgumentException if required information is invalid
     */
    public Visitor(String id, String name, int age, String ticketType) {
        super(id, name, age);
        setTicketType(ticketType);
    }

    /**
     * Compares visitors by age, then ID.
     * @param other object to compare
     * @return age order, with ID as the tie-break; use equals for identity
     */
    @Override
    public int compareTo(Visitor other) {
        int ageOrder = Integer.compare(getAge(), other.getAge());
        return ageOrder != 0 ? ageOrder : getId().compareTo(other.getId());
    }

    /**
     * Returns visitor ticket type.
     * @return visitor ticket type
     */
    public String getTicketType() { return ticketType; }

    /**
     * Validates and updates the visitor's ticket type.
     * @param value text to validate
     */
    public void setTicketType(String value) {
        ticketType = requireText(value, "Ticket type");
    }

    /**
     * Checks visitor identity by ID.
     * @param other object to compare
     * @return true for another visitor with the same ID
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof Visitor && getId().equals(((Visitor) other).getId());
    }

    /**
     * Returns hash of the identifier used by equals.
     * @return hash of the identifier used by equals
     */
    @Override
    public int hashCode() { return getId().hashCode(); }

    /**
     * Returns readable details of this object.
     * @return readable details of this object
     */
    @Override
    public String toString() {
        return "Visitor{" + basicInfo() + ", ticket=" + ticketType + "}";
    }
}
