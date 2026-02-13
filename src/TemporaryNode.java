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


   //starts the connection with a server socket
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

    //send PUT to the full node
    //if node is one of the 3 closest, store
    //otherwise receive FAILED, send NEAREST and find a suitable node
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
                String keyHashIDHex = HashID.bytesToHex(keyHashID);

                Map<String, String> nearestResult = nearest(keyHashIDHex);
                List<NodeInfo> closestNodes = new ArrayList<>();

                for (String entity : nearestResult.keySet()){
                    closestNodes.add(new NodeInfo(entity, nearestResult.get(entity), 0));
                }

                for (NodeInfo node : closestNodes){
                    node.distance = HashID.calculateDistance(keyHashID, HashID.computeHashID(node.name+"\n"));
                }

                this.end("Received failed from node");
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

    //send GET request to full node
    //if receive SUCCESS exit
    //if not, do NEAREST to find the closest node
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
        } catch (Exception e) {
            System.err.println("Error during GET operation: " + e.getMessage());
            return null;
        }
    }

    //end connection with the node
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

    //notify the full node
    public void sendNotify(String name){
        try {
            out.write("NOTIFY? \n" + name + "\n" + "127.0.0.1:2244\n");
            out.flush();
            System.out.println("Sent: NOTIFY?" + "\n" + name + "\n" + "127.0.0.1:2244");

            String response = in.readLine();
            System.out.println("Received: " + response + "\n");

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    //send nearest request to full  node
    public Map<String, String> nearest(String hex){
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

    //send echo to full node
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
            System.out.println("Response: " + response);
            return false;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }
}
