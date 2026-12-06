import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/** Registers facilities by unique ID and distinguishes service visits from unique visitors. */
public final class Park {

    /** Creates an empty park. */
    public Park() {
    }

    private final Map<String, Attraction> attractions = new LinkedHashMap<>();

    private final Map<String, Toilet> toilets = new LinkedHashMap<>();

    private final AtomicLong totalServices = new AtomicLong();

    /**
     * Registers an unused ID; attractions and toilets share the same ID space.
     * @param attraction attraction to register
     * @return true if registered, false if the ID already exists
     */
    public synchronized boolean register(Attraction attraction) {
        if (attractions.containsKey(attraction.getId()) || toilets.containsKey(attraction.getId())) {
            System.out.println("Registration rejected; duplicate facility ID: " + attraction.getId());
            return false;
        }
        synchronized (attraction) {
            attraction.attachTo(this);
            attractions.put(attraction.getId(), attraction);
            totalServices.addAndGet(attraction.getServiceCount());
        }
        System.out.println("Registered: " + attraction);
        return true;
    }

    /**
     * Registers an unused ID; attractions and toilets share the same ID space.
     * @param toilet toilet to register
     * @return true if registered, false if the ID already exists
     */
    public synchronized boolean register(Toilet toilet) {
        if (attractions.containsKey(toilet.getId()) || toilets.containsKey(toilet.getId())) {
            System.out.println("Registration rejected; duplicate facility ID: " + toilet.getId());
            return false;
        }
        toilets.put(toilet.getId(), toilet);
        System.out.println("Registered: " + toilet);
        return true;
    }

    /**
     * Looks up an attraction directly by its unique ID.
     * @param id facility identifier
     * @return matching attraction, or an empty Optional
     */
    public synchronized Optional<Attraction> findAttraction(String id) {
        Attraction found = attractions.get(id);
        System.out.println("Find facility " + id + "：" + (found == null ? "not found" : found));
        return Optional.ofNullable(found);
    }

    /**
     * Looks up a toilet directly by its unique ID.
     * @param id facility identifier
     * @return matching toilet, or an empty Optional
     */
    public synchronized Optional<Toilet> findToilet(String id) {
        return Optional.ofNullable(toilets.get(id));
    }

    /**
     * Returns independent list of registered attraction references.
     * @return independent list of registered attraction references
     */
    public synchronized List<Attraction> getAttractions() { return new ArrayList<>(attractions.values()); }

    /**
     * Returns independent list of registered toilet references.
     * @return independent list of registered toilet references
     */
    public synchronized List<Toilet> getToilets() { return new ArrayList<>(toilets.values()); }

    /** Atomically adds actual service visits from registered attractions. */
    void recordServices(int count) {
        totalServices.addAndGet(count);
    }

    /**
     * Returns shared total of completed service visits.
     * @return shared total of completed service visits
     */
    public long getTotalServices() { return totalServices.get(); }

    /**
     * Counts served visitors by ID across all histories, excluding waiting-only visitors. Read final totals after workers finish.
     * @return number of served visitor IDs
     */
    public long getDistinctVisitorCount() {
        Set<Visitor> visitors = new HashSet<>();
        for (Attraction attraction : getAttractions()) {
            visitors.addAll(attraction.getHistory());
        }
        return visitors.size();
    }

    /** Displays each attraction's visits, park visits and unique served visitors. */
    public void printStatistics() {
        for (Attraction attraction : getAttractions()) {
            System.out.println(attraction.getId() + " visits=" + attraction.getServiceCount());
        }
        System.out.println("Park total visits=" + getTotalServices() + "; park unique visitors=" + getDistinctVisitorCount());
    }
}
