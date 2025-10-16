package bgu.spl.net.impl.stomp;

import bgu.spl.net.api.StompMessagingProtocol;
import bgu.spl.net.frames.ConnectedFrame;
import bgu.spl.net.frames.ErrorFrame;
import bgu.spl.net.frames.Frame;
import bgu.spl.net.frames.MessageFrame;
import bgu.spl.net.frames.ReceiptFrame;
import bgu.spl.net.impl.ConnectionsImpl;
import bgu.spl.net.srv.Connections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class StompProtocolImpl implements StompMessagingProtocol<String> {
    private int connectionId;
    private Connections<String> connections;
    private boolean shouldTerminate = false;
    private ConcurrentHashMap<String, String> userCredentials; // Username to password map
    private AtomicInteger messageId = new AtomicInteger();
    public StompProtocolImpl() {
        this.userCredentials = new ConcurrentHashMap<>();
    }

    @Override
    public void start(int connectionId, Connections<String> connections) {
        this.connectionId = connectionId;
        this.connections = connections;
        this.messageId.set(0);
    }

    @Override
    public String process(String message) {
        System.out.println("Received message: " + message);
        Frame frame = parseFrame(message); // Parse the STOMP frame
        System.out.println("Parsed frame: " + frame.toString());
        System.out.println("Command: " + frame.command);

        switch (frame.command) {
            case "CONNECT":
                return handleConnect(frame);
            case "SUBSCRIBE":
                return handleSubscribe(frame);
            case "UNSUBSCRIBE":
                return handleUnSubscribe(frame);
            case "SEND":
                return handleSend(frame);
            case "DISCONNECT":
                return handleDisconnect(frame);
            default:
                return new ErrorFrame("Unknown command", frame.getHeader("receipt")).toString();
        }
    }

    @Override
    public boolean shouldTerminate() {
        return shouldTerminate;
    }

    private String handleConnect(Frame frame) {
        String username = frame.getHeader("login");
        String passcode = frame.getHeader("passcode");

        if (username == null || passcode == null) {
            return frame.toError("Invalid connect request", "Missing login or passcode").toString();
        }

        if (isLoggedIn(username)) {
            return frame.toError("User already logged in", "This user is already logged in").toString();
        }

        if (!userCredentials.containsKey(username)) {
            userCredentials.put(username, passcode); // New user
            addConnection(username);
            return new ConnectedFrame().toString();
        }

        if (!userCredentials.get(username).equals(passcode)) {
            return frame.toError("Wrong password", "Invalid credentials provided").toString();
        }
        
        addConnection(username); // Successful login
        return new ConnectedFrame().toString();
    }

    private String handleSubscribe(Frame frame) {
        String destination = frame.getHeader("destination");
        String subscriptionId = frame.getHeader("id");
        if (destination == null || subscriptionId == null) {
            return frame.toError("Invalid subscription", "Missing destination or subscription ID").toString();
        }
        
        ((ConnectionsImpl<String>) connections).subscribe(destination, connectionId ,subscriptionId);
        if (subscriptionId != null && subscriptionId != "") {
            ReceiptFrame receiptFrame = new ReceiptFrame(subscriptionId);
            System.out.println(receiptFrame.toString());
            connections.send(connectionId, receiptFrame.toString());
        }
        return null;
    }

    private String handleSend(Frame frame) {
        String destination = frame.getHeader("destination");
        Integer msgId = messageId.incrementAndGet();
        String body = frame.body;
        if (destination == null) {
            return frame.toError("Invalid send request", "Missing destination header").toString();
        }

        String subscriptionId =((ConnectionsImpl<String>) connections).findSubscriptionEntry(destination,connectionId).getSubscriptionId() ;
        if (subscriptionId == null) {
            return frame.toError("Invalid send request", "didnt subscribed").toString();
        }
    
        connections.send(destination.substring(1), new MessageFrame(destination, subscriptionId, Integer.toString(msgId), body).toString());
        String receiptVal = frame.getHeader("receipt");
        if (receiptVal != null && receiptVal != "") {
            ReceiptFrame receiptFrame = new ReceiptFrame(receiptVal);
            connections.send(connectionId, receiptFrame.toString());
        }
        return null;
    }

    private String handleUnSubscribe(Frame frame) {
        String subscriptionId = frame.getHeader("id");

        if (subscriptionId == null) {
            return frame.toError("Invalid unsubscribe", "Missing subscription ID").toString();
        }

        ((ConnectionsImpl<String>) connections).unsubscribe(subscriptionId, connectionId);
        
        if (subscriptionId != null && subscriptionId != "") {
            ReceiptFrame receiptFrame = new ReceiptFrame(subscriptionId);
            connections.send(connectionId, receiptFrame.toString());
        }
    
        return null;
    }
    
    private String handleDisconnect(Frame frame) {
        String receiptVal = frame.getHeader("receipt");
        if (receiptVal == null || receiptVal == "") {
            return frame.toError("Missing receipt header in DISCONNECT","DISCONNECT must have a receipt header").toString();
        }
        String username = getUsernameByConnectionId(connectionId);
        if (username != null) {
            removeConnection(username);
        }
        ReceiptFrame receiptFrame = new ReceiptFrame(receiptVal);
        connections.send(connectionId, receiptFrame.toString());
        connections.disconnect(connectionId);
        shouldTerminate = true;
        return null;
    }

    private boolean isLoggedIn(String username) {
        return ((ConnectionsImpl<String>) connections).getConnectionId(username) != null;
    }

    private void addConnection(String username) {
        ((ConnectionsImpl<String>) connections).UsernameToConnectionId.put(username, connectionId);
    }

    private void removeConnection(String username) {
        ((ConnectionsImpl<String>) connections).logout(username);
    }

    private String getUsernameByConnectionId(int connectionId) {
        for (Map.Entry<String, Integer> entry : ((ConnectionsImpl<String>) connections).UsernameToConnectionId.entrySet()) {
            if (entry.getValue() == connectionId) {
                return entry.getKey();
            }
        }
        return null;
    }

    private Frame parseFrame(String message) {
        // Normalize line endings and trim unnecessary whitespaces
        message = message.replace("\r\n", "\n").trim();
    
        // Split the message into header and body parts
        String[] parts = message.split("\n\n", 2);
        String[] lines = parts[0].split("\n");
    
        // Ensure there is at least one line for the command
        if (lines.length == 0 || lines[0].trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid frame: missing command.");
        }
    
        String command = lines[0].trim();  // Remove extra spaces
        Frame frame = new Frame(command) {};  // Base Frame class for unknown types
    
        // Parse headers
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (!line.isEmpty()) {  // Skip empty lines
                String[] headerParts = line.split(":", 2);
                if (headerParts.length == 2) {
                    frame.addHeader(headerParts[0].trim(), headerParts[1].trim());
                }
            }
        }
    
        // Set body if present
        if (parts.length > 1) {
            String body = parts[1].replace("\0", "").trim();  // Remove null characters
            frame.setBody(body);
        }
    
        return frame;
    }
    
}
