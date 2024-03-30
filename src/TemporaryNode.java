// IN2011 Computer Networks
// Coursework 2023/2024
//
// Submission by
// Merin Muhammad
// 220028896
// Merin.Muhammad@city.ac.uk


import java.io.*;
import java.net.InetAddress;
import java.net.Socket;
import java.sql.SQLOutput;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// DO NOT EDIT starts
interface TemporaryNodeInterface {
    public boolean start(String startingNodeName, String startingNodeAddress);
    public boolean store(String key, String value);
    public String get(String key);
}
// DO NOT EDIT ends


public class TemporaryNode implements TemporaryNodeInterface {

   private Socket socket;
   private Writer out;
   private BufferedReader in;
   private Map<String, String> visitedNodes = new HashMap<>();

   public String connectedNodeName;
   public String connectedNodeAddress;

    private int calculateDistance(byte[] hash1, byte[] hash2) {
//        byte[] hash1 = hexStringToByteArray(hashID1);
//        byte[] hash2 = hexStringToByteArray(hashID2);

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

    public boolean start(String startingNodeName, String startingNodeAddress) {
	// Implement this!
	// Return true if the 2D#4 network can be contacted
	// Return false if the 2D#4 network can't be contacted
        connectedNodeName = startingNodeName;
        connectedNodeAddress = startingNodeAddress;
        String[] addressSplit = startingNodeAddress.split(":");
        try {
            socket = new Socket(InetAddress.getByName(addressSplit[0]), Integer.parseInt(addressSplit[1]));
            out = new OutputStreamWriter(socket.getOutputStream());
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            out.write("START 1 " + startingNodeName + "\n");
            out.flush();
            System.out.println("START 1 " + startingNodeName);

            String response = in.readLine();
            System.out.println("Received: " + response + "\n");
            visitedNodes.put(startingNodeName, startingNodeAddress);
            return response.startsWith("START");
        } catch (IOException e) {
//            throw new RuntimeException(e);
            System.out.println(e.getMessage());
            return false;
        }
    }

    public boolean store(String key, String value) {
	// Implement this!
	// Return true if the store worked
	// Return false if the store failed
        try {

            int keyNo = key.split("\n").length;
            int valueNo = value.split("\n").length;

            out.write("PUT? " + keyNo + " " + valueNo + "\n" + key + value);
            out.flush();
            System.out.println("Sent: PUT? " + keyNo + " " + valueNo + "\n" + key + value);

            String response = in.readLine();

            if (response.equals("SUCCESS")) {
                System.out.println("Received: SUCCESS");
                return true;
            } else if (response.equals("FAILED")){
                System.out.println("Received: FAILED");

                byte[] keyHashID = HashID.computeHashID(key);
                String keyHashIDHex = bytesToHex(keyHashID);

                Map<String, String> nearestResult = sendNearest(keyHashIDHex);
                List<NodeInfo> closestNodes = new ArrayList<>();

                for (String entity : nearestResult.keySet()){
//                    String nodeName = entity;
//                    String nodeAddress = nearestResult.get(entity);
                    closestNodes.add(new NodeInfo(entity, nearestResult.get(entity), 0));
                }

                for (NodeInfo node : closestNodes){
                    node.distance = calculateDistance(keyHashID, HashID.computeHashID(node.name+"\n"));
                }

                this.end("Received failed from node");

                NodeInfo closest = closestNodes.get(0);

                for (NodeInfo node : closestNodes){
                    if (node.distance < closest.distance){
                        closest = node;
                    }
                }

                System.out.println("Closest node: " + closest.name + " " + closest.address);

                if (start(closest.name, closest.address)) {
                    return store(key, value);
                }
            }
            return false;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public String get(String key) {
	// Implement this!
	// Return the string if the get worked
	// Return null if it didn't
        try {
            if (!key.endsWith("\n")){
                key += "\n";
            }

            int keyNo = key.split("\n").length;

            out.write("GET? " + keyNo + "\n");
            out.write(key);
            out.flush();

            System.out.println("Sent: GET? " + keyNo);

            String response = in.readLine();

            if (response.startsWith("VALUE")) {
                int valueNo = Integer.parseInt(response.split(" ")[1]);
                StringBuilder value = new StringBuilder();

                for (int i = 0; i < valueNo; i++){
                    value.append(in.readLine());
                    if (i < valueNo - 1){
                        value.append("\n");
                    }
                }

                String result = value.toString();

                System.out.println("Received: VALUE " + valueNo + "\n" + result);
                return result;

            } else if (response.startsWith("NOPE")){
                System.out.println("Received: NOPE");

                byte[] keyHashID = HashID.computeHashID(key);
                String keyHashIDHex = bytesToHex(keyHashID);

                Map<String, String> nearestResult = sendNearest(keyHashIDHex);
                List<NodeInfo> closestNodes = new ArrayList<>();

                for (String entity : nearestResult.keySet()){
//                    String nodeName = entity;
//                    String nodeAddress = nearestResult.get(entity);
                    closestNodes.add(new NodeInfo(entity, nearestResult.get(entity), 0));
                }

                for (NodeInfo node : closestNodes){
                    node.distance = calculateDistance(keyHashID, HashID.computeHashID(node.name+"\n"));
                }

                NodeInfo closest = closestNodes.get(0);

                for (NodeInfo node : closestNodes){
                    if (node.distance <= closest.distance && !visitedNodes.containsKey(node.name)){
                        closest = node;
                    }
                }

                System.out.println("Visited nodes:");
                for (String node : visitedNodes.keySet()){
                    System.out.println(node);
                    System.out.println(visitedNodes.get(node));
                }

//                if (closest.name.equals(connectedNodeName)) return null;

                if (visitedNodes.containsKey(closest.name)){
                    System.out.println("All nodes visited");
                    return null;
                }

                System.out.println("Closest node: " + closest.name + " " + closest.address);

                this.end("Received nope from node");

                if (start(closest.name, closest.address)) {
                    if (get(key) != null){
                        visitedNodes = new HashMap<>();
                    }
                    visitedNodes.put(connectedNodeName, connectedNodeAddress);
                    return get(key);
                }
//                visitedNodes = new HashMap<>();
                visitedNodes.put(connectedNodeName, connectedNodeAddress);
                return null;
            } else {
                visitedNodes.put(connectedNodeName, connectedNodeAddress);
                return null;
            }
        } catch (IOException e) {
            System.out.println("IO error during get operation: " + e.getMessage());
            return null;
        } catch (Exception e) {
            System.err.println("Error during GET operation: " + e.getMessage());
            return null;
        }
    }

    public void end(String reason) {
        try {
            out.write("END " + reason + "\n");
            out.flush();
            System.out.println("Sent: END " + reason);
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing the communication: " + e.getMessage());
        }
    }

    public void sendNotify(String name){
        try {
            out.write("NOTIFY? \n" + name + "\n" + "127.0.0.1:2244\n");
//            out.write(name + "\n");
//            out.write("127.0.0.1:2244");
            out.flush();
            System.out.println("Sent: NOTIFY?" + "\n" + name + "\n" + "127.0.0.1:2244");

            String response = in.readLine();
            System.out.println("Received: " + response + "\n");

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public Map<String, String> sendNearest(String hex){
        try {
            Map<String, String> result = new HashMap<>();
            out.write("NEAREST? " + hex + "\n");
            out.flush();
            System.out.println("Sent: NEAREST? " + hex);

//            System.out.println(0);
            String response = in.readLine();
//            System.out.println(1);

            System.out.println("Received: " + response);
            int nodeNo = Integer.parseInt(response.split(" ")[1]);
            String nodeName;
            String nodeAddress;
            for (int i = 0; i < nodeNo; i++){
                nodeName = in.readLine();
                nodeAddress = in.readLine();
                result.put(nodeName, nodeAddress);
                System.out.println(nodeName + "\n" + nodeAddress);
            }

            return result;

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean echo(){
        try {
            out.write("ECHO\n");
            out.flush();
            System.out.println("Sent: ECHO");

            String response = in.readLine();
            if (response.equals("OHCE")){
                System.out.println("Received: OHCE\n");
                return true;
            }
            return false;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    public static void main(String[] args) {
        TemporaryNode node = new TemporaryNode();
        if (node.start("Merin.Muhamamd@city.ac.uk:YourNodeName", "127.0.0.1:2244")) {
            System.out.println("Connected to the network.");
            node.sendNotify("Abdu.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Mo.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Himi.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Taha.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Nazifa.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Aram.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Metin.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Rideone.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Amna.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Arzu.Muhamamd@city.ac.uk:YourNodeName");
            node.sendNotify("Niriksha.Muhamamd@city.ac.uk:YourNodeName");

            boolean storeSuccess = node.store("Welcome\n","Hello\nWorld!\n");
//            System.out.println("Store operation was " + (storeSuccess ? "successful" : "unsuccessful"));

            String value = node.get("Welcome");
//            System.out.println("Get operation returned: " + value);

            node.end("Completed tasks");
        } else {
            System.out.println("Failed to connect to the network.");
        }
    }
}
