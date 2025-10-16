#include "../include/Frame.h"
#include <sstream>
using namespace std;
// Frame class implementation

Frame::Frame(const string &cmd) : command(cmd), headers(), body("") {}

Frame::~Frame() = default;

void Frame::addHeader(const string& key, const string& value) {
    headers[key] = value;
}

string Frame::getHeader(const string& key) const {
    auto it = headers.find(key);
    return (it != headers.end()) ? it->second : "";
}

void Frame::setBody(const string& bodyContent) {
    body = bodyContent;
}

string Frame::getBody() const {
    return body;
}

string Frame::toString() const {
    ostringstream oss;
    oss << command << "\n"; // Add the command
    for (const auto& pair : headers) {
        oss << pair.first << ":" << pair.second << "\n"; // Add headers
    }
    oss << "\n" << body << '\0'; // Add body and null character
    return oss.str();
}

// Factory functions to create specific STOMP frames

Frame createConnectFrame(const string& host, const string& login, const string& passcode) {
    Frame frame("CONNECT");
    frame.addHeader("accept-version", "1.2");
    frame.addHeader("host", host);
    frame.addHeader("login", login);
    frame.addHeader("passcode", passcode);
    return frame;
}

Frame createDisconnectFrame(const string& receipt) {
    Frame frame("DISCONNECT");
    frame.addHeader("receipt", receipt);
    return frame;
}

Frame createSendFrame(const string& destination, const string& bodyContent) {
    Frame frame("SEND");
    frame.addHeader("destination", "/" + destination);
    frame.setBody(bodyContent);
    return frame;
}

Frame createSubscribeFrame(const string& destination, int id) {
    Frame frame("SUBSCRIBE");
    frame.addHeader("destination", "/" + destination);
    frame.addHeader("id", to_string(id));
    return frame;
}

Frame createUnsubscribeFrame(int id) {
    Frame frame("UNSUBSCRIBE");
    frame.addHeader("id", to_string(id));
    return frame;
}

Frame createMessageFrame(const string& destination, const string& messageId, const string& subscription, const string& body) {
    Frame frame("MESSAGE");
    frame.addHeader("destination", destination);
    frame.addHeader("message-id", messageId);
    frame.addHeader("subscription", subscription);
    frame.setBody(body);
    return frame;
}
