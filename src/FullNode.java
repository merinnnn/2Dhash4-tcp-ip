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

    boolean started = false;

    private String nodeName;  //= "Merin.Muhamamd@city.ac.uk:Merin-Node,v1.0"; //name of my fullNode
    private String nodeAddress; //address of the fullNode
    private byte[] selfHashID; //hashID of the fullNode

    private ServerSocket serverSocket; //listening socket
    private Socket clientSocket; //receiving socket
    private final Map<String, String> store = new Hashtable<>(); //hash table that stores key-value pairs
    private final Map<Integer, List<NodeInfo>> networkMap = new HashMap<>();    //network map that stores fullNodes

    private BufferedReader in; //reader
    private OutputStreamWriter out; //writer

    private String connectedNodeName = null; //node connected to
    private String connectedNodeAddress = null; //node connected to

    private NodeInfo selfNode; //self node


    //update the network map
    private void updateNetworkMap(NodeInfo newNode) {
        int dist = newNode.distance;

        List<NodeInfo> nodesAtDistance = networkMap.computeIfAbsent(dist, k -> new ArrayList<>());

        //check if node is already in the map
        if (!nodesAtDistance.contains(newNode)) {

            //add if less than 3 nodes at distance
            if (nodesAtDistance.size() < 3) {
                nodesAtDistance.add(newNode);
                checkHashTable();
            } else {
                //remove node before adding
                if (checkActive(nodesAtDistance)) {
                    nodesAtDistance.remove(0);
                }
                nodesAtDistance.add(newNode);
                checkHashTable();
            }

        } else {
            //re insert node if already present
            nodesAtDistance.remove(newNode);
            nodesAtDistance.add(newNode);
        }

    }


    //check if connection to the node is still available
    private boolean checkActive(List<NodeInfo> nodesAtDistance) {
        for (NodeInfo nodeInfo : nodesAtDistance) {
            if (sendStart(nodeName, nodeInfo.address)) {
                //if unable to communicate, remove the node
                if (!sendEcho()) {
                    nodesAtDistance.remove(nodeInfo);
                    System.out.println("NODE NAME: " + nodeInfo.name + " ADDRESSED: " + nodeInfo.address);
                    sendEnd("Removed " + nodeInfo.name + " from the network");
                    return false;
                }
            } else {
                //if unable to contact, remove the node
                nodesAtDistance.remove(nodeInfo);
                sendEnd("Connection failed");
                return false;
            }
            sendEnd("Node is active");
        }
        return true;
    }

    //check that current node is still one of the 3 closests everytime a node is added
    private void checkHashTable(){
        for (String key : store.keySet()) {
            String keyHashIDHex = "";
            try {
                byte[] keyHashID = HashID.computeHashID(key + "\n");
                keyHashIDHex = HashID.bytesToHex(keyHashID);
            } catch (Exception e) {
                e.printStackTrace();
                System.err.println("Error computing hashID: " + e.getMessage());
            }

            List<NodeInfo> closests = doNearest(keyHashIDHex);
            if (!closests.contains(selfNode)){
                NodeInfo closest = closests.get(0);
                if (sendStart(nodeName, closest.address)){
                    if (sendStore(key, store.get(key))){
                        store.remove(key);
                    }
                }
            }
        }
    }


    //connect to the node
    public boolean listen(String ipAddress, int portNumber) {
	// Implement this!
	// Return true if the node can accept incoming connections
	// Return false otherwise
        this.nodeAddress = ipAddress + ":" + portNumber;
        System.out.println(nodeAddress);

        try {
            InetAddress addr = InetAddress.getByName(ipAddress);
            serverSocket = new ServerSocket(portNumber, 50, addr);
            System.out.println("Node listening on port " + portNumber);

            try {
                clientSocket = serverSocket.accept();
                in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                out = new OutputStreamWriter(clientSocket.getOutputStream());
            } catch (IOException e) {
                e.printStackTrace();
            }

            return true;
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Could not listen on " + ipAddress + ":" + portNumber);
            System.err.println(e.getMessage());
            return false;
        }
    }


    //keep looking for new commands
    public void handleIncomingConnections(String startingNodeName, String startingNodeAddress) {
        // Implement this!

        this.nodeName = startingNodeName;

        try {
            this.selfHashID = HashID.computeHashID(this.nodeName + "\n");
        } catch (Exception e) {
            e.printStackTrace();
        }

        selfNode = new NodeInfo(this.nodeName, this.nodeAddress, 0);
        updateNetworkMap(selfNode);

        while (true) {

            try {
                if (clientSocket.isClosed()) {  //node is listening for new connections
                    clientSocket = serverSocket.accept();
                    in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                    out = new OutputStreamWriter(clientSocket.getOutputStream());
                }

                if (in.ready()) {   //if ready to read
                    handleClient(in, out);
                }

            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


    //handle all commands
    private void handleClient(BufferedReader in, OutputStreamWriter out) {
        try {

            //if inputLine is not null
            String inputLine;
            while ((inputLine = in.readLine()) != null) {

                //handle start command first
                if (inputLine.startsWith("START") && !started) {
                    handleStartRequest(in, out, inputLine);
                    started = true;
                    return;
                }

                //only if start received first
                if (started) {
                    //end if receive start again
                    if (inputLine.startsWith("START")) {
                        sendEndToTemp(in, out, "Already received START");
                    }
                    //handle end
                    if (inputLine.startsWith("END")) {
                        handleEndRequest(in, out, inputLine);
                    }

                    //handle all possible commands
                    if (inputLine.startsWith("ECHO?")) {
                        handleEchoRequest(in, out, inputLine);
                    } else if (inputLine.startsWith("PUT?")) {
                        handlePutRequest(in, out, inputLine);
                    } else if (inputLine.startsWith("GET?")) {
                        handleGetRequest(in, out, inputLine);
                    } else if (inputLine.startsWith("NEAREST?")) {
                        handleNearestRequest(in, out, inputLine);
                    } else if (inputLine.startsWith("NOTIFY?")) {
                        handleNotifyRequest(in, out, inputLine);
                    } else {
                        //end if unrecognized command
                        sendEndToTemp(in, out, "Unrecognized command: " + inputLine);
                    }
                } else {
                    //end if start not received
                    sendEndToTemp(in, out, "Start not received");
                }
                out.flush();
            }
        } catch (IOException e){
            //
        }catch (Exception e) {
            System.err.println("Error handling client: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //receive and send START
    private void handleStartRequest(BufferedReader in, OutputStreamWriter out, String inputLine) {
        try {
            System.out.println("Received: " + inputLine);
            out.write("START 1 " + nodeName + "\n");
            out.flush();
            System.out.println("START 1 " + nodeName + "\n");
            started = true;
        } catch (IOException e) {
            System.err.println("Start Error: " + e.getMessage());
        }
    }

    //close socket, reader and writer if receive END
    private void handleEndRequest(BufferedReader in, OutputStreamWriter out, String inputLine) {
        try {
            System.out.println("Received: " + inputLine);
            if (in != null) in.close();
            if (out != null) out.close();
            if (clientSocket != null) clientSocket.close();
            started = false;
        } catch (IOException e) {
            System.err.println("End " + e.getMessage());
        }
    }

    //close connection and send END to connected node
    private void sendEndToTemp(BufferedReader in, OutputStreamWriter out, String reason) {
        try {
            out.write("END " + reason + "\n");
            out.flush();
            started = false;
            System.out.println("Sent: END " + reason);
            if (in != null) in.close();
            if (out != null) out.close();
            if (clientSocket != null) clientSocket.close();
        } catch (IOException e) {
            System.err.println("End Error: " + e.getMessage());
        }
    }

    //send OHCE if receive ECHO
    private void handleEchoRequest(BufferedReader in, OutputStreamWriter out, String inputLine) {
        try {
            System.out.println("Received: " + inputLine);
            out.write("OHCE\n");
            out.flush();
        } catch (IOException e) {
            System.err.println("Echo Error: " + e.getMessage());
        }
    }

    //store in hash table if one of the three nearest nodes
    //of not one of the three nearest, return failed
    //calculate distance to find the closests
    private void handlePutRequest(BufferedReader in, OutputStreamWriter out, String inputLine) {
        try {
            System.out.println("Received: " + inputLine);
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
                    byte[] keyHashID = HashID.computeHashID(key + "\n");
                    keyHashIDHex = HashID.bytesToHex(keyHashID);
                } catch (Exception e) {
                    e.printStackTrace();
                    System.err.println("Error computing hashID: " + e.getMessage());
                    out.write("FAILED\n");
                    out.flush();
                    System.out.println("Sent: FAILED\n");
                }

                System.out.println("Closest Nodes:");
                for (NodeInfo node : doNearest(keyHashIDHex)) {
                    System.out.println("Node Name: " + node.name + ", Node Address: " + node.address + ", Distance: " + node.distance);
                }
                if (doNearest(keyHashIDHex).contains(new NodeInfo(this.nodeName, this.nodeAddress, 0))) {
                    store.put(keyHashIDHex, value);
                    out.write("SUCCESS\n");
                    out.flush();
                    System.out.println("Sent: SUCCESS\n");
                } else {
                    out.write("FAILED\n");
                    out.flush();
                    System.out.println("Sent: FAILED\n");
                }

            }
            else {
                sendEndToTemp(in, out, "Unrecognized command: " + inputLine);
            }
        } catch (IOException e) {
            System.err.println("Put Error: " + e.getMessage());
        }
    }

    //receive key and return value if key present in hash table
    //return NOPE if key not present
    private void handleGetRequest(BufferedReader in, OutputStreamWriter out, String inputLine) {
        try {
            System.out.println("Received: " + inputLine);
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
                String keyHashIDHex = HashID.bytesToHex(keyHashID);

                if (store.containsKey(keyHashIDHex)) {
                    String[] values = store.get(keyHashIDHex).split("\n");
                    out.write("VALUE " + values.length + "\n");
                    System.out.println("Sent: VALUE " + values.length);
                    for (String value : values) {
                        out.write(value + "\n");
                        System.out.println(value);
                    }
                    out.flush();
                } else {
                    System.out.println("Sent: NOPE");
                    out.write("NOPE\n");
                    out.flush();
                }
                System.out.println();
            } else {
                sendEndToTemp(in, out, "Unrecognized command: " + inputLine);
            }
        } catch (Exception e) {
            System.err.println("Get Error: " + e.getMessage());
        }
    }

    //add node to network map
    private void handleNotifyRequest(BufferedReader in, OutputStreamWriter out, String inputLine) {
        try {
            System.out.println("Received: " + inputLine);
            String nodeName = in.readLine();
            String nodeAddress = in.readLine();
            System.out.println(nodeName + "\n" + nodeAddress);

            byte[] nodeByte = HashID.computeHashID(nodeName + "\n");
            int distance = HashID.calculateDistance(selfHashID, nodeByte);
            updateNetworkMap(new NodeInfo(nodeName, nodeAddress, distance));

            out.write("NOTIFIED\n");
            out.flush();
            System.out.println("Sent: NOTIFIED\n");

            System.out.println("Updated Network Map:");
            for (Map.Entry<Integer, List<NodeInfo>> entry : networkMap.entrySet()) {
                int ss = entry.getKey();
                List<NodeInfo> values = entry.getValue();
                for (NodeInfo v : values) {
                    System.out.println(ss + " => " + v.name);
                }
            }
            System.out.println();
        } catch (Exception e) {
            System.err.println("Notify Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //return three closest nodes
    private void handleNearestRequest(BufferedReader in, OutputStreamWriter out, String inputLine) {
        try {
            System.out.println("Received: " + inputLine);
            String[] headerParts = inputLine.split(" ");
            if (headerParts.length == 2) {
                String hex = headerParts[1];

                List<NodeInfo> nodes = doNearest(hex);

                out.write("NODES " + nodes.size() + "\n");
                System.out.println("Sent: NODES " + nodes.size());
                if (nodes.size() > 0) {
                    for (NodeInfo node : nodes) {
                        out.write(node.name + "\n");
                        out.write(node.address + "\n");
                        System.out.println(node.name + "\n" + node.address);
                    }
                    System.out.println();
                }
                out.flush();
            }
        else {
            out.write("NODES 0\n");
            out.flush();
            System.out.println("Sent: NODES 0 \n");
            }
        } catch (IOException e) {
            System.err.println("Nearest Error: " + e.getMessage());
        }
    }

    //find three closest nodes
    private List<NodeInfo> doNearest(String hex){
        int distance = HashID.calculateDistance(selfHashID, HashID.hexStringToByteArray(hex));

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

//        for (int i = distance; i>=0 && result.size()<3; i--){
//            List<NodeInfo> values = networkMap.get(i);
//            if (values == null) continue;
//            for (NodeInfo value : values){
//                if (result.size() < maxNodes) {
//                    result.add(value);
//                } else if (result.size() == maxNodes) {
//                    break;
//                }
//            }
//        }

        for (NodeInfo value : result){
            updateNetworkMap(value);
        }

        return result;
    }


    //send start request
    private boolean sendStart (String nodeName, String nodeAddress) {
        connectedNodeName = TNode.passiveMapping(nodeName, nodeAddress);
        connectedNodeAddress = nodeAddress;


        if (connectedNodeName == null) return false;

        //update network map with the node connected to
        byte[] nodeByte = null;
        try {
            nodeByte = HashID.computeHashID(connectedNodeName + "\n");
        } catch (Exception e) {
            e.printStackTrace();
        }
        int distance = HashID.calculateDistance(selfHashID, nodeByte);
        updateNetworkMap(new NodeInfo(connectedNodeName, nodeAddress, distance));

        //notify the other node
        sendNotify();

        return true;
    }

    //store in a new full node
    private boolean sendStore (String key, String value) {
        return TNode.store(key, value);
    }

    //get from a full node
    private String sendGet(String key) {
        return TNode.get(key);
    }

    //notify a full node
    private boolean sendNotify() {
        return TNode.notify(nodeName, nodeAddress);
    }

    //send nearest to a full node
    private Map<String, String> sendNearest (String hex) {
        return TNode.nearest(hex);
    }

    //send echo to a full node
    private boolean sendEcho () {
        return TNode.echo();
    }

    //end connection with a full node
    private void sendEnd (String reason) {
        connectedNodeName = null;
        connectedNodeAddress = null;
        TNode.end(reason);
    }

}
