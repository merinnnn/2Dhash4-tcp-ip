// IN2011 Computer Networks
// Coursework 2023/2024
//
// Submission by
// Merin Muhammad
// 220028896
// Merin.Muhammad@city.ac.uk


import java.io.*;
import java.net.Socket;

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

    public boolean start(String startingNodeName, String startingNodeAddress) {
	// Implement this!
	// Return true if the 2D#4 network can be contacted
	// Return false if the 2D#4 network can't be contacted
        String[] addressSplit = startingNodeAddress.split(":");
        try {
            socket = new Socket(addressSplit[0], Integer.parseInt(addressSplit[1]));
            out = new OutputStreamWriter(socket.getOutputStream());
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            out.write("START 1 " + startingNodeName + "\n");
            out.flush();

            String response = in.readLine();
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
//            if (!key.endsWith("\n")){
//                key += "\n";
//            }
//            if (!value.endsWith("\n")){
//                value += "\n";
//            }
            int keyNo = key.split("\n").length;
            int valueNo = value.split("\n").length;

            out.write("PUT? " + keyNo + " " + valueNo + "\n" + key + value);
//            out.write(key);
//            out.write(value);
            out.flush();

            String response = in.readLine();
            System.out.println(response);
            return response.equals("SUCCESS");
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
                return value.toString();
            } else {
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

    public void endCommunication(String reason) {
        try {
            out.write("END " + reason);
            out.flush();
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing the communication: " + e.getMessage());
        }
    }

    public void sendNotify(String name){
        try {
            out.write("NOTIFY? \n");
            out.write(name + "\n");
            out.write("127.0.0.1:2244");
            out.flush();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void main(String[] args) {
        TemporaryNode node = new TemporaryNode();
        if (node.start("Merin.Muhamamd@city.ac.uk:YourNodeName", "127.0.0.1:2244")) {
            System.out.println("Connected to the network.");
            node.sendNotify("abdu.Muhamamd@city.ac.uk:YourNodeName");
//            node.sendNotify("mo.Muhamamd@city.ac.uk:YourNodeName");
//            node.sendNotify("himi.Muhamamd@city.ac.uk:YourNodeName");
//            node.sendNotify("Merin.Muhamamd@city.ac.uk:YourNodeName");

            boolean storeSuccess = node.store("Welcome\n","Hello\nWorld!\n");
            System.out.println("Store operation was " + (storeSuccess ? "successful" : "unsuccessful"));

            String value = node.get("Welcome");
            System.out.println("Get operation returned: " + value);

            node.endCommunication("Completed tasks");
        } else {
            System.out.println("Failed to connect to the network.");
        }
    }
}
