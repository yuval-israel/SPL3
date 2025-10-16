package bgu.spl.net.frames;

public class ErrorFrame extends Frame {
    public ErrorFrame(String errorMessage, String receiptId) {//need fixing to match the guidelines
        super("ERROR");
        addHeader("message", errorMessage);
        if (receiptId != null && !receiptId.isEmpty()) {
            addHeader("receipt-id", receiptId);
        }
    }

    // Optional: Add detailed error message in the body
    public void setDetailedError(String detailedMessage) {
        setBody(detailedMessage);
    }
}
