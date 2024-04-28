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
import java.util.*;

public class TNode{

    private static Socket socket;
    private static Writer out;
    private static BufferedReader in;
    private static Map<String, String> visitedNodes = new HashMap<>();

    private static String connectedNodeName;
    private static String connectedNodeAddress;


    public static boolean start(String startingNodeName, String startingNodeAddress) {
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

    public static String passiveMapping(String startingNodeName, String startingNodeAddress) {
        // Implement this!
        // Return true if the 2D#4 network can be contacted
        // Return false if the 2D#4 network can't be contacted
        connectedNodeName = startingNodeName;
        connectedNodeAddress = startingNodeAddress;
        String[] addressSplit = startingNodeAddress.split(":");
        if (addressSplit.length != 2){
            return null;
        }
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
//            return response.startsWith("START");
            if (response.startsWith("START")){
                return connectedNodeName;
            }
            return null;
        } catch (IOException e) {
//            throw new RuntimeException(e);
            System.out.println(e.getMessage());
            return null;
        }
    }

    public static boolean store(String key, String value) {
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
                String keyHashIDHex = HashID.bytesToHex(keyHashID);

                Map<String, String> nearestResult = nearest(keyHashIDHex);
                List<NodeInfo> closestNodes = new ArrayList<>();

                for (String entity : nearestResult.keySet()){
                    closestNodes.add(new NodeInfo(entity, nearestResult.get(entity), 0));
                }

                for (NodeInfo node : closestNodes){
                    node.distance = HashID.calculateDistance(keyHashID, HashID.computeHashID(node.name+"\n"));
                }

                end("Received failed from node");
                System.out.println("Sent: END Received failed from node");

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

    public static String get(String key) {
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
                String keyHashIDHex = HashID.bytesToHex(keyHashID);

                Map<String, String> nearestResult = nearest(keyHashIDHex);
                List<NodeInfo> closestNodes = new ArrayList<>();

                for (String entity : nearestResult.keySet()){
                    closestNodes.add(new NodeInfo(entity, nearestResult.get(entity), 0));
                }

                for (NodeInfo node : closestNodes){
                    node.distance = HashID.calculateDistance(keyHashID, HashID.computeHashID(node.name+"\n"));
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

                end("Received nope from node");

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
        } catch (Exception e) {
            System.err.println("Error during GET operation: " + e.getMessage());
            return null;
        }
    }

    public static void end(String reason) {
        try {
            if (out != null) {
                out.write("END " + reason + "\n");
                out.flush();
                System.out.println("Sent: END " + reason);
            }
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing the communication: " + e.getMessage());
        }
    }

    public static boolean notify(String nodeName, String nodeAddress){
        try {
            out.write("NOTIFY? \n" + nodeName+ "\n" + nodeAddress + "\n");
//            out.write(name + "\n");
//            out.write("127.0.0.1:2244");
            out.flush();
            System.out.println("Sent: NOTIFY?" + "\n" + nodeName + "\n" + nodeAddress);

            String response = in.readLine();
            System.out.println("Received: " + response + "\n");

            return response.startsWith("NOTIFIED");

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static Map<String, String> nearest(String hex){
        try {
            Map<String, String> result = new HashMap<>();
            out.write("NEAREST? " + hex + "\n");
            out.flush();
            System.out.println("Sent: NEAREST? " + hex);

            String response = in.readLine();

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

    public static boolean echo(){
        try {
            out.write("ECHO\n");
            out.flush();
            System.out.println("Sent: ECHO");

            String response = in.readLine();
            if (response.equals("OHCE")){
                System.out.println("Received: OHCE\n");
                return true;
            }
            System.out.println("Response: " + response);
            return false;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

}
