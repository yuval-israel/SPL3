#ifndef FRAME_H
#define FRAME_H

#include <string>
#include <unordered_map>
using namespace std;
class Frame {
protected:
    string command; // STOMP command (e.g., CONNECT, SUBSCRIBE)
    unordered_map<string, string> headers; // Headers in key-value pairs
    string body; // Body content (optional)

public:
    // Constructor
    Frame(const string &cmd);

    // Destructor
    virtual ~Frame();

    // Add or update a header
    void addHeader(const string& key, const string& value);

    // Get a header value
    string getHeader(const string& key) const;

    // Set the body
    void setBody(const string& bodyContent);

    // Get the body
    string getBody() const;

    // Serialize the frame into a STOMP-compatible string
    string toString() const;
};

// Factory functions for specific STOMP frames
Frame createConnectFrame(const string& host, const string& login, const string& passcode);
Frame createDisconnectFrame(const string& receipt);
Frame createSendFrame(const string& destination, const string& bodyContent);
Frame createSubscribeFrame(const string& destination, int id);
Frame createUnsubscribeFrame(int id);
Frame createMessageFrame(const string& destination, const string& messageId, const string& subscription, const string& body);

#endif // FRAME_H
