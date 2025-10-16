package bgu.spl.net.frames;

import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;

public abstract class Frame {
    public String command;                   // STOMP command (e.g., CONNECTED, MESSAGE)
    protected Map<String, String> headers;     // Headers in key-value pairs
    public String body;                     // Body content (optional)

    public Frame(String command) {
        this.command = command;
        this.headers = new HashMap<>();
        this.body = "";
    }

    // Add a header
    public void addHeader(String key, String value) {
        headers.put(key, value);
    }

    // Get a header value
    public String getHeader(String key) {
        return headers.getOrDefault(key, "");
    }

    // Set the body
    public void setBody(String body) {
        this.body = body;
    }

    // Serialize to STOMP frame format
    public String toString() {
        StringJoiner frame = new StringJoiner("\n");
        frame.add(command); // Add command at the top
        headers.forEach((key, value) -> frame.add(key + ":" + value));
        frame.add(""); // Empty line separates headers from body
        frame.add(body);
        return frame.toString() + '\u0000'; // Null character to terminate the frame
    }
    public ErrorFrame toError(String errorMessage, String reason) {
        String receiptId = headers.getOrDefault("receipt", ""); // Use receipt if available
        ErrorFrame errorFrame = new ErrorFrame(errorMessage, receiptId);

        // Add details of the problematic frame to the body
        StringJoiner bodyBuilder = new StringJoiner("\n");
        bodyBuilder.add("The message:");
        bodyBuilder.add("-----");
        bodyBuilder.add(toString().replace("\0", "")); // Include original frame without null char
        bodyBuilder.add("-----");
        bodyBuilder.add(reason);

        errorFrame.setDetailedError(bodyBuilder.toString()+ '\u0000');
        return errorFrame;
    }
}
