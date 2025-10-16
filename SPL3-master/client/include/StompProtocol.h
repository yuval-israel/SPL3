#ifndef STOMP_PROTOCOL_H
#define STOMP_PROTOCOL_H

#include "../include/ConnectionHandler.h"
#include <set>
#include <string>
#include <unordered_map>
#include <mutex>
using namespace std;
class StompProtocol {
private:
    ConnectionHandler &connectionHandler;
    bool isConnected;
    int subscriptionId;
    set<string> subscriptions;
    bool isFirstConnect;
    string username;
    string password;
    map<string, int> channelToId;
    int recipt_id;


public:
    explicit StompProtocol(ConnectionHandler &connectionHandler);

    // STOMP Commands
    bool connect(const string &host, const string &username, const string &password);
    void subscribe(const string &destination);
    void unsubscribe(const string &destination);
    void send(const string &destination, const string &message);
    void disconnect();

    string processReport(const string &filepath);
    string processSummary(const string &channel, const string &user, const string &filepath);

    // Handle commands and server responses
    void processCommand(const string &command, mutex &connectionMutex, mutex &eventsMutex, mutex &frameMutex, bool &loggedIn, condition_variable &connectCond, bool &frameWait, condition_variable &frameCond);
    void handleServerResponse(const string &response, mutex &eventsMutex);

    ConnectionHandler &getConnectionHandler(); // Accessor
    void setIsConnected(bool connected);
    bool getIsConnected() const{
        return isConnected;
    }
    ~StompProtocol();
};

#endif // STOMP_PROTOCOL_H
