import java.util.*;


//class that stores information about a node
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
    }

}
