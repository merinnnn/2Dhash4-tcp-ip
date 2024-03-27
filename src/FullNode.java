// IN2011 Computer Networks
// Coursework 2023/2024
//
// Submission by
// Merin Muhammad
// 220028896
// Merin.Muhammad@city.ac.uk


import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;

// DO NOT EDIT starts
interface FullNodeInterface {
    public boolean listen(String ipAddress, int portNumber);
    public void handleIncomingConnections(String startingNodeName, String startingNodeAddress);
}
// DO NOT EDIT ends


public class FullNode implements FullNodeInterface {

    private String nodeName;
    private String nodeAddress;
    private String selfHashID;

    private ServerSocket serverSocket;
    private final Map<String, String> store = new Hashtable<>();
    private final Map<Integer, List<NodeInfo>> networkMap = new HashMap<>();

    public void setupCurrentNode(String nodeName, String nodeAddress) {
        this.nodeName = nodeName;
        this.nodeAddress = nodeAddress;
        try {
            byte[] nodeByte = HashID.computeHashID(this.nodeName + "\n");
            this.selfHashID = bytesToHex(nodeByte);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        NodeInfo selfNode = new NodeInfo(this.nodeName, this.nodeAddress, 0);
        updateNetworkMap(selfNode);
    }

    private void updateNetworkMap(NodeInfo newNode) {
        int dist = newNode.distance;

        // Ensure the list for this distance exists before attempting to access or modify it
        List<NodeInfo> nodesAtDistance = networkMap.computeIfAbsent(dist, k -> new ArrayList<>());

        if (nodesAtDistance.size() < 3) {
            nodesAtDistance.add(newNode);
        } else {
            // Assuming you want to remove the oldest (first) and add the new node when there are already 3 nodes
            nodesAtDistance.remove(0);
            nodesAtDistance.add(newNode);
        }

    }

    private void addToNetworkMap(int distance, NodeInfo node){
//        if (!networkMap.containsKey(distance)){
//            networkMap.put(distance, new ArrayList<>());
//        }
//        networkMap.get(distance).add(node);
        networkMap.computeIfAbsent(distance, k -> new ArrayList<>()).add(node);
    }

    private void removeOldestFromNetworkMap(int distance){
        if (networkMap.containsKey(distance)){
            networkMap.get(distance).remove(0);
            if (networkMap.get(distance).isEmpty()){
                networkMap.remove(distance);
            }
        }
    }

    private int calculateDistance(String hashID1, String hashID2) {
        byte[] hash1 = hexStringToByteArray(hashID1);
        byte[] hash2 = hexStringToByteArray(hashID2);

        int matchingBits = 0;
        boolean mismatchFound = false;

        // Iterate byte by byte
        for (int i = 0; i < Math.min(hash1.length, hash2.length) && !mismatchFound; i++) {
            byte b1 = hash1[i];
            byte b2 = hash2[i];

            // Compare bit by bit starting from the most significant bit
            for (int bit = 7; bit >= 0; bit--) {
                if (((b1 >> bit) & 1) == ((b2 >> bit) & 1)) {
                    matchingBits++;
                } else {
                    // Once a mismatch is found, stop counting
                    mismatchFound = true;
                    break;
                }
            }
        }

        // Distance is 256 (total bits in SHA-256 hash) minus the number of matching leading bits
        return 256 - matchingBits;
    }


    private byte[] hexStringToByteArray(String s) {
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i+1), 16));
        }
        return data;
    }
    private static String bytesToHex(byte[] hash) {
        StringBuilder hexString = new StringBuilder(2 * hash.length);
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }


    public boolean listen(String ipAddress, int portNumber) {
	// Implement this!
	// Return true if the node can accept incoming connections
	// Return false otherwise

        try {
            serverSocket = new ServerSocket(portNumber, 50, InetAddress.getByName(ipAddress));
            return true;
        } catch (IOException e) {
            System.err.println("Could not listen on " + ipAddress + ":" + portNumber);
            System.err.println(e.getMessage());
            return false;
        }
    }
    
    public void handleIncomingConnections(String startingNodeName, String startingNodeAddress) {
	// Implement this!
        try {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new Thread(() -> handleClient(clientSocket)).start();
            }
        } catch (IOException e) {
            System.err.println("Error accepting connection");
            System.err.println(e.getMessage());
        }
    }

    private void handleClient(Socket clientSocket) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
             Writer out = new OutputStreamWriter(clientSocket.getOutputStream())) {

            String inputLine;
            boolean started = false;
            while ((inputLine = in.readLine()) != null) {
                System.out.println(inputLine);

                if (inputLine.startsWith("START") && !started) {
                    // Simulate agreeing on protocol version and acknowledging the node's name
                    // For simplicity, echoing back the received message or sending a predetermined response
                    out.write("START 1 FullNodeAcknowledged\n");
                    started = true;
                    continue;
                }

                if (started) {
                    // If an END message is received, prepare to close the connection
                    if (inputLine.startsWith("END")) {
                        System.out.println("Received end command: " + inputLine.substring(4));
                        in.close();
                        out.close();
                        if (serverSocket != null) serverSocket.close();
                        started = false;
                        break;
                    }

                    if (inputLine.startsWith("ECHO?")) {
                        out.write("OHCE\n");


                    } else if (inputLine.startsWith("PUT?")) {
                        // Expected format: PUT? <key> <value> key value
                        String[] headerParts = inputLine.split(" ");
                        if (headerParts.length == 3) {
                            int keyNo = Integer.parseInt(headerParts[1]);
                            int valueNo = Integer.parseInt(headerParts[2]);

                            StringBuilder keyBuilder = new StringBuilder();
                            for (int i = 0; i < keyNo; i++) {
                                keyBuilder.append(in.readLine());
                                if (i < keyNo - 1) {
                                    keyBuilder.append("\n");
                                }
                            }
                            String key = keyBuilder.toString();
                            System.out.println(key);

                            StringBuilder valueBuilder = new StringBuilder();
                            for (int i = 0; i < valueNo; i++) {
                                valueBuilder.append(in.readLine());
                                if (i < valueNo - 1) {
                                    valueBuilder.append("\n");
                                }
                            }
                            String value = valueBuilder.toString();
                            System.out.println(value);

                            String keyHashIDHex = "";
                            try {
//                                byte[] valueHashID = HashID.computeHashID(value + "\n");
//                                String valueHashIDHex = bytesToHex(valueHashID);

                                byte[] keyHashID = HashID.computeHashID(key + "\n");
                                keyHashIDHex = bytesToHex(keyHashID);
                            } catch (Exception e) {
                                System.err.println("Error computing hashID: " + e.getMessage());
                                out.write("FAILED\n");
                            }

//                            for (Map.Entry<Integer, List<NodeInfo>> entry : networkMap.entrySet()) {
//                                int ss = entry.getKey();
//                                List<NodeInfo> values = entry.getValue();
//                                for (NodeInfo v : values) {
//                                    System.out.println(ss + " => " + v.name);
//                                }
//                            }

                            for (NodeInfo node : handleNearestRequest(keyHashIDHex)) {
                                System.out.println("Node Name: " + node.name + ", Node Address: " + node.address + ", Distance: " + node.distance);
                            }
                            System.out.println(handleNearestRequest(keyHashIDHex).contains(new NodeInfo(this.nodeName, this.nodeAddress, 0)));

                            if (handleNearestRequest(keyHashIDHex).contains(new NodeInfo(this.nodeName, this.nodeAddress, 0))){
                                store.put(keyHashIDHex, value);
                                out.write("SUCCESS\n");
                                System.out.println(1);
                            } else {
                                out.write("FAILED\n");
                            }

                        } else {
                            out.write("FAILED\n");
                        }


                    } else if (inputLine.startsWith("GET?")) {
                        // Expected format: GET? <key>
                        String[] headerParts = inputLine.split(" ", 2);
                        if (headerParts.length == 2) {
                            int keyNo = Integer.parseInt(headerParts[1]);

                            StringBuilder keyBuilder = new StringBuilder();
                            for (int i = 0; i < keyNo; i++) {
                                keyBuilder.append(in.readLine());
                                if (i < keyNo - 1) {
                                    keyBuilder.append("\n");
                                }
                            }
                            String key = keyBuilder.toString();
                            byte[] keyHashID = HashID.computeHashID(key + "\n");
                            String keyHashIDHex = bytesToHex(keyHashID);

                            if (store.containsKey(keyHashIDHex)){
                                String[] values = store.get(keyHashIDHex).split("\n");
                                out.write("VALUE " + values.length + "\n");
                                for (String value : values){
                                    out.write(value + "\n");
                                }
                            }
                        }


                    } else if (inputLine.startsWith("NEAREST?")) {
                        // This is simplified. A real implementation would compute distances and return closest nodes
                        String[] headerParts = inputLine.split(" ");
                        if (headerParts.length == 2){
                            String hex = headerParts[1];
                            List<NodeInfo> nodes = handleNearestRequest(hex);
                            out.write("NODES " + nodes.size() + "\n");
                            for (NodeInfo node : nodes){
                                out.write(node.name + "\n");
                                out.write(node.address + "\n");
                            }
                        } else {
                            out.write("NODES 0\n");
                        }


                    } else if (inputLine.startsWith("NOTIFY?")) {
                        // Expected format: NOTIFY? <name> <address>
                        String nodeName = in.readLine(); // Node name
                        String nodeAddress = in.readLine(); // Node address
                        handleNotifyRequest(nodeName, nodeAddress);
                        out.write("NOTIFIED\n");
                        for (Map.Entry<Integer, List<NodeInfo>> entry : networkMap.entrySet()) {
                            int ss = entry.getKey();
                            List<NodeInfo> values = entry.getValue();
                            for (NodeInfo v : values) {
                                System.out.println(ss + " => " + v.name);
                            }
                        }
                    }
                }
                out.flush();
            }
        } catch (Exception e) {
            System.err.println("Error handling client: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing client socket: " + e.getMessage());
            }
        }
    }

    private void handleNotifyRequest(String nodeName, String nodeAddress) throws Exception {
        byte[] nodeByte = HashID.computeHashID(nodeName + "\n");
        String nodeHashID = bytesToHex(nodeByte);

        int distance = calculateDistance(selfHashID, nodeHashID);

        updateNetworkMap(new NodeInfo(nodeName, nodeAddress, distance));
    }

    private List<NodeInfo> handleNearestRequest(String hex){
        int distance = calculateDistance(selfHashID, hex);


        int maxNodes = 3;
        List<Map.Entry<Integer, Integer>> diffs = new ArrayList<>();
        for (Integer key : networkMap.keySet()){
            int diff = Math.abs(key - distance);
            diffs.add(new AbstractMap.SimpleEntry<>(diff, key));
        }
        diffs.sort(Map.Entry.comparingByKey());
        List<NodeInfo> result = new ArrayList<>();
        for (Map.Entry<Integer, Integer> diffEntry : diffs){
            if (result.size() >= maxNodes) break;
            List<NodeInfo> values = networkMap.get(diffEntry.getValue());
            for (NodeInfo value : values){
                result.add(value);
                if (result.size() == maxNodes) break;
            }
        }

        return result;
    }


    public static void main(String[] args) {
        FullNode node = new FullNode();
        node.setupCurrentNode("Merin.Muhamamd@city.ac.uk:YourNodeName", "127.0.0.1:2244");

        if (node.listen("localhost", 2244)) {
            System.out.println("Full Node listening on localhost:2244");
            node.handleIncomingConnections("Merin.Muhamamd@city.ac.uk:YourNodeName", "127.0.0.1:2244");
        }
    }
}
