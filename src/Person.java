/** Common numeric identity, name and age for employees and visitors. */
public abstract class Person {

    private final String id;

    private String name;

    private int age;

    /**
     * Creates a person with validated identity, name and age.
     * @param id nonempty identifier; person IDs must contain digits only
     * @param name required name
     * @param age age from 0 to 120
     * @throws IllegalArgumentException if required information is invalid
     */
    protected Person(String id, String name, int age) {
        this.id = requireId(id);
        updateBasicInfo(name, age);
    }

    /**
     * Validates digit-only IDs without imposing an integer size limit.
     * @param id nonempty identifier; person IDs must contain digits only
     * @return validated ID with leading zeroes preserved
     */
    public static String requireId(String id) {
        if (id == null || !id.matches("[0-9]+")) {
            throw new IllegalArgumentException("Person ID must be a nonempty digit-only string");
        }
        return id;
    }

    /**
     * Validates required text and removes surrounding whitespace.
     * @param value text to validate
     * @param label field name used in errors
     * @return validated text with surrounding whitespace removed
     */
    public static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value.strip();
    }

    /**
     * Validates both values before updating either field.
     * @param name required name
     * @param age age from 0 to 120
     */
    public final void updateBasicInfo(String name, int age) {
        String checkedName = requireText(name, "Name");
        if (age < 0 || age > 120) {
            throw new IllegalArgumentException("Age must be between 0 and 120");
        }
        this.name = checkedName;
        this.age = age;
    }

    /**
     * Returns unchanged identifier.
     * @return unchanged identifier
     */
    public final String getId() { return id; }

    /**
     * Returns name.
     * @return name
     */
    public final String getName() { return name; }

    /**
     * Returns age in years.
     * @return age in years
     */
    public final int getAge() { return age; }

    /**
     * Formats the common fields for subclass displays.
     * @return ID, name and age for display
     */
    protected String basicInfo() {
        return "ID=" + id + ", name=" + name + ", age=" + age;
    }
}
