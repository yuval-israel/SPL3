package bgu.spl.net.frames;

public class ReceiptFrame extends Frame {
    public ReceiptFrame(String receiptId) {
        super("RECEIPT");
        addHeader("receipt-id", receiptId);
    }
}