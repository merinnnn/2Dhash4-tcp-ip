import java.util.*;

public class NodeInfo {
    String name;
    String address;
    int distance;


    public NodeInfo(String name, String address, int distance) {
        this.name = name;
        this.address = address;
        this.distance = distance;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NodeInfo nodeInfo = (NodeInfo) o;
        return Objects.equals(name, nodeInfo.name) &&
                Objects.equals(address, nodeInfo.address) &&
                Objects.equals(distance, nodeInfo.distance);
        // Note: You might also want to include 'distance' in the equality check,
        // depending on your application's logic.
    }


}

class ClosestValuesFinder {

    public static <T> List<T> findClosestValues(Map<Integer, List<T>> map, int targetKey, int valuesPerNode) {
        // List to hold the differences and corresponding keys
        List<Map.Entry<Integer, Integer>> diffs = new ArrayList<>();

        // Calculate the difference for each key and store it with the key
        for (Integer key : map.keySet()) {
            int diff = Math.abs(key - targetKey);
            diffs.add(new AbstractMap.SimpleEntry<>(diff, key));
        }

        // Sort the list by the difference
        diffs.sort(Map.Entry.comparingByKey());

        List<T> result = new ArrayList<>();
        int valuesAdded = 0;

        for (Map.Entry<Integer, Integer> diffEntry : diffs) {
            if (valuesAdded >= valuesPerNode) break; // Stop if we've added enough values

            List<T> values = map.get(diffEntry.getValue());
            for (T value : values) {
                result.add(value);
                valuesAdded++;
                // Check after adding each value if we've reached the required number
                if (valuesAdded == valuesPerNode) break;
            }
        }

        return result;
    }
    public static void main(String[] args) {
        // Example usage
        Map<Integer, List<String>> map = new HashMap<>();
        map.put(1, Collections.singletonList("Value1"));
        map.put(2, Collections.singletonList("Value2"));
        map.put(4, Collections.singletonList("Value4"));
        map.put(5, Collections.singletonList("Value5"));
        map.put(7, Collections.singletonList("Value7"));
        map.put(8, Collections.singletonList("Value8"));

        System.out.println(findClosestValues(map, 3, 3)); // Should return values in 2, 4, 5
        System.out.println(findClosestValues(map, 4, 3)); // Should return values in 2, 4, 5
        System.out.println(findClosestValues(map, 9, 3)); // Should return values in 5, 7, 8
    }
}
