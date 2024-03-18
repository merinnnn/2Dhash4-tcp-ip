// IN2011 Computer Networks
// Coursework 2023/2024
//
// Submission by
// Merin Muhammad
// 220028896
// Merin.Muhammad@city.ac.uk


import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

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
    private final Map<String, String> store = new ConcurrentHashMap<>();
    private final Map<Integer, Set<NodeInfo>> networkMap = new ConcurrentHashMap<>();

    public void setupNode(String nodeName, String nodeAddress) {
        this.nodeName = nodeName;
        this.nodeAddress = nodeAddress;
//        this.selfHashID = calculateHashID(nodeName);
        initializeNetworkMap();
    }

    private void initializeNetworkMap() {
        // Include self in the network map with distance 0
        NodeInfo selfNode = new NodeInfo(nodeName, nodeAddress, 0);
        Set<NodeInfo> selfSet = new HashSet<>();
        selfSet.add(selfNode);
        networkMap.put(0, selfSet);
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
             PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {

            String inputLine;
            boolean started = false;
            while ((inputLine = in.readLine()) != null) {
                System.out.println(inputLine);

                if (inputLine.startsWith("START") && !started) {
                    // Simulate agreeing on protocol version and acknowledging the node's name
                    // For simplicity, echoing back the received message or sending a predetermined response
                    out.println("START 1 FullNodeAcknowledged");
                    started = true;
                    continue;
                }

                // If an END message is received, prepare to close the connection
                if (inputLine.startsWith("END")) {
                    System.out.println("Received end command: " + inputLine.substring(4));
                    in.close();
                    out.close();
                    if (serverSocket != null) serverSocket.close();
                    break;
                }

                if (inputLine.startsWith("ECHO?")) {
                    out.println("OHCE");
                } else if (inputLine.startsWith("PUT?")) {
                    // Expected format: PUT? <key> <value> key value
                    String[] headerParts = inputLine.split(" ");
                    if (headerParts.length == 3) {
                        int keyNo = Integer.parseInt(headerParts[1]);
                        int valueNo = Integer.parseInt(headerParts[2]);

                        StringBuilder keyBuilder = new StringBuilder();
                        for (int i = 0; i < keyNo; i++){
                            keyBuilder.append(in.readLine());
                            if (i < keyNo - 1){
                                keyBuilder.append("\n");
                            }
                        }
                        String key = keyBuilder.toString();

                        StringBuilder valueBuilder = new StringBuilder();
                        for (int i = 0; i < valueNo; i++){
                            valueBuilder.append(in.readLine());
                            if (i < valueNo - 1){
                                valueBuilder.append("\n");
                            }
                        }
                        String value = valueBuilder.toString();

                        try {
                            byte[] valueHashID = HashID.computeHashID(value + "\n");
                            String valueHashIDHex = bytesToHex(valueHashID);

                            byte[] keyHashID = HashID.computeHashID(value + "\n");
                            String keyHashIDHex = bytesToHex(keyHashID);

                            store.put(keyHashIDHex, value);
                            out.println("SUCCESS");

                        } catch (Exception e) {
                            System.err.println("Error computing hashID: " + e.getMessage());
                            out.println("FAILED");
                        }
                    } else {
                        out.println("FAILED");
                    }
                } else if (inputLine.startsWith("GET?")) {
                    // Expected format: GET? <key>
                    String[] parts = inputLine.split(" ", 2);
                    if (parts.length == 2) {
                        String key = parts[1];
                        String value = store.getOrDefault(key, null);
                        if (value != null) {
                            out.println("VALUE " + value);
                        } else {
                            out.println("NOPE");
                        }
                    }
                } else if (inputLine.startsWith("NEAREST?")) {
                    // This is simplified. A real implementation would compute distances and return closest nodes
                    out.println("NODES 0"); // Indicates no closest nodes found or not implemented
                } else if (inputLine.startsWith("NOTIFY?")) {
                    // Expected format: NOTIFY? <node> <address>
                    String[] parts = inputLine.split(" ", 3);
                    if (parts.length == 3) {
                        String nodeName = parts[1];
                        String nodeAddress = parts[2];
//                        networkMap.put(nodeName, nodeAddress);
                        out.println("NOTIFIED");
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error handling client: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing client socket: " + e.getMessage());
            }
        }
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

    public static void main(String[] args) {
        FullNode node = new FullNode();
        if (node.listen("localhost", 2244)) {
            System.out.println("Full Node listening on localhost:2244");
            System.out.println(1);
            node.handleIncomingConnections("Merin.Muhamamd@city.ac.uk:YourNodeName", "127.0.0.1:2244");
            System.out.println(2);
        }
    }
}
