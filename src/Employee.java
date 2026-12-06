/** An employee with a position who can inspect supported facilities. */
public final class Employee extends Person {

    private String position;

    /**
     * Creates an employee with a required position.
     * @param id nonempty identifier; person IDs must contain digits only
     * @param name required name
     * @param age age from 0 to 120
     * @param position required employee position
     * @throws IllegalArgumentException if required information is invalid
     */
    public Employee(String id, String name, int age, String position) {
        super(id, name, age);
        setPosition(position);
    }

    /**
     * Returns employee position.
     * @return employee position
     */
    public String getPosition() { return position; }

    /**
     * Validates and updates the employee's position.
     * @param position required employee position
     */
    public void setPosition(String position) {
        this.position = requireText(position, "Position");
    }

    /**
     * Starts an inspection through the common interface.
     * @param target object supporting inspections
     */
    public void performInspection(Inspectable target) {
        java.util.Objects.requireNonNull(target, "Inspection target must not be null").startInspection(this);
    }

    /**
     * Records the result and reopens the inspected object.
     * @param target object supporting inspections
     * @param result inspection result
     */
    public void completeInspection(Inspectable target, String result) {
        java.util.Objects.requireNonNull(target, "Inspection target must not be null").finishInspection(result);
    }

    /**
     * Returns readable details of this object.
     * @return readable details of this object
     */
    @Override
    public String toString() {
        return "Employee{" + basicInfo() + ", position=" + position + "}";
    }
}
