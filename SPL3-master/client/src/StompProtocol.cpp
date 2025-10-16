#include "../include/StompProtocol.h"
#include "../include/Frame.h"
#include "../include/json.hpp"
#include "../include/StatisticalFolder.h"
#include <fstream>
#include <iostream>
#include <ostream>
#include <set>
#include <sstream>
#include <string>
using namespace std;
#include <mutex>
string loggedOutID = "";


StompProtocol::StompProtocol(ConnectionHandler &connectionHandler)
        : connectionHandler(connectionHandler), isConnected(false), subscriptionId(0), subscriptions() , isFirstConnect(true), username(""), password(""), channelToId(), recipt_id (0) {
        subscriptions = set<string>();
    }
void StompProtocol::processCommand(const string &command, mutex &connectionMutex, mutex &eventsMutex, mutex &frameMutex, bool &loggedIn, condition_variable &connectCond, bool &frameWait, condition_variable &frameCond) {
    
    istringstream iss(command);
    string action;
    iss >> action;

    if (action == "login") {
        string host, username, password;
        iss >> host >> username >> password;
        if (host.empty() || username.empty() || password.empty()) {
            std::cerr << "login command needs 3 args: {host:port} {username} {password}." << std::endl;
            return;
        }
        if (isConnected) {
            cout << "User already logged in" << endl;
        } else {
            cout << "Starting connect to " << host << "..." << endl;
            if (connect(host, username, password)) {
                isFirstConnect = false;
                loggedIn = true;
                lock_guard<std::mutex> lk{connectionMutex};
                connectCond.notify_all();
        }
    } 
    }
    else if (action == "join") {
        string channel;
        iss >> channel;
        if (isConnected) {
            subscribe(channel);
            std::cout << "Joined Channel " << channel << std::endl;//wait for miri
            frameWait = true;
            unique_lock<std::mutex> lk{frameMutex};
            frameCond.wait(lk, [&frameWait] { return !frameWait; });
        } else {
            cout << "User is not logged in" << endl;
        }
    } 
    else if (action == "exit") {
        string channel;
        iss >> channel;
        if (isConnected) {
            unsubscribe(channel);
            frameWait = true;
            unique_lock<std::mutex> lk{frameMutex};
            frameCond.wait(lk, [&frameWait] { return !frameWait; });
        } else {
            cout << "User is not logged in" << endl;
        }
    } 
    else if (action == "report") {
        string filepath;
        iss >> filepath;
        string report;
        if (isConnected) {
            processReport(filepath);
        } else {
            cout << "User is not logged in" << endl;
        }
    } 
    else if (action == "summary") {
        string channel, user, filename;
        iss >> channel >> user >> filename;
        if (isConnected) {
            eventsMutex.lock();
            cout << processSummary(channel, user, filename) << endl;
            eventsMutex.unlock();
        } else {
            cout << "User is not logged in" << endl;
        }
    } 
    else if (action == "logout") {
        if (isConnected) {
            frameWait = true;
            loggedOutID = "0" + to_string(recipt_id);
            disconnect();
            loggedIn = false;
            recipt_id++;

        } else {
            cout << "User is not logged in" << endl;
        }
    } 
    else {
        cout << "Illegal command, please try a different one" << action << endl;
    }
    
}
bool StompProtocol::connect(const string &host, const string &username, const string &password) {
    Frame frame = createConnectFrame(host, username, password);
    string serializedFrame = frame.toString();
    cout << "Sending CONNECT frame: " << serializedFrame << endl;//delete
    if (!isConnected && !isFirstConnect) {
        connectionHandler.connect();
    }
    if (!connectionHandler.sendLine(serializedFrame)) {
        cerr << "Failed to send CONNECT frame." << endl;
        return false;
    }

    string response;
    if (!connectionHandler.getFrameAscii(response, '\0')) {
        cerr << "Failed to receive response for CONNECT frame." << endl;
        
        return false;
    }

    if (response.find("CONNECTED") != string::npos) {
        std::cout << "Server response: " << response << std::endl;//delete
        isConnected = true;
        cout << "Successfully connected to the server." << endl;
        this->username = username;
        this->password = password;
        return true;
    }

    cerr << "Connection failed. Server response: " << response << endl;
    return false;

}

void StompProtocol::disconnect() {
    
    Frame frame = createDisconnectFrame("0" + to_string(recipt_id));
    username = "";
    password = "";
    isConnected = false;
    string serializedFrame = frame.toString();
    connectionHandler.sendLine(serializedFrame);
    cout<<"Disconnecting..."<<endl;
    subscriptions.clear();
    channelToId.clear();
}

void StompProtocol::subscribe(const string &channel) {
    subscriptionId++;
    Frame frame = createSubscribeFrame(channel, subscriptionId);
    string serializedFrame = frame.toString();
    connectionHandler.sendLine(serializedFrame);
    subscriptions.insert(channel);
    channelToId[channel] = subscriptionId;
}

void StompProtocol::unsubscribe(const string &channel) {
    Frame frame = createUnsubscribeFrame(channelToId[channel]);
    string serializedFrame = frame.toString();
    connectionHandler.sendLine(serializedFrame);
    subscriptions.erase(channel);
}

void StompProtocol::send(const string &destination, const string &message) {
    Frame frame = createSendFrame(destination, message);
    string serializedFrame = frame.toString();
    connectionHandler.sendLine(serializedFrame);
}

string StompProtocol::processReport(const string &filepath) {

    StatisticalFolder &folder = StatisticalFolder::getInstance();
    names_and_events parsedData = parseEventsFile(filepath);
    string result;

    for (const auto &event : parsedData.events) {
        if (event.get_channel_name().empty()) {
            cerr << "Error: Event is missing channel name" << endl;
            continue;
        }
        else if (subscriptions.find(event.get_channel_name()) == subscriptions.end())
        {
            cerr << "You are not registered to channel police " << event.get_channel_name() << endl;
            return "";
        }
        
        string body = "user:" + username +
                           "\ncity:" + event.get_city() +
                           "\nevent name:" + event.get_name() +
                           "\ndate time:" + to_string(event.get_date_time());
                           
        
        body += "\ngeneral information:\n";
        std::map<std::string, std::string> infor = event.get_general_information();

        for (auto const& [key, val] : infor) {
              body += "\t"+ key + ":" + val + "\n";
        }
        body += "description:\n" + event.get_description();

        // Log the event and send the frame
        folder.logEvent(username, event);
        Frame frame = createSendFrame(event.get_channel_name(), body);
        result += frame.toString() + "\n";
    }
    connectionHandler.sendLine(result);
    return result;
}

string StompProtocol::processSummary(const string &channel, const string &user, const string &filepath) {

    StatisticalFolder &folder = StatisticalFolder::getInstance();
    string summary = folder.getEventSummary(user, channel);

    ofstream file(filepath);
    if (file.is_open()) {
        file << summary;
        file.close();
        return "Summary written successfully to " + filepath;
    } else {
        return "Error: Could not write to file " + filepath;
    }
}

void StompProtocol::handleServerResponse(const string &response, mutex &eventsMutex) {
    if (!isConnected&&response.find("RECEIPT")==0) {
        connectionHandler.close();
        return;
            }
    cout << "Server response: " << response << endl;
    StatisticalFolder &folder = StatisticalFolder::getInstance(); // Singleton instance
    if (response.find("MESSAGE") == 0) {
        eventsMutex.lock();
        size_t bodyStart = response.find("\n\n");
        if (bodyStart != string::npos) {
            string messageBody = response.substr(bodyStart + 2);

            // Create an Event object from the message body
            Event event(messageBody);

            // Log the event in the statistical folder
            if (!event.getEventOwnerUser().empty() && !event.get_channel_name().empty()) {
                folder.logEvent(event.getEventOwnerUser(), event);
                cout << "[EMERGENCY REPORT] Logged event from user: " 
                     << event.getEventOwnerUser() 
                     << " in channel: " << event.get_channel_name() << endl;
            } else {
                cout << "[MESSAGE] " << messageBody << endl;
            }
        }
        eventsMutex.unlock();
    } 
    else if (response.find("RECEIPT") == 0) {
        cout << "[RECEIPT] " << response << endl;
        size_t idPos = response.find("receipt-id:");
        if (idPos != string::npos) {
            string receiptId = response.substr(idPos + 11);
            cout << "[RECEIPT] Acknowledged: " << receiptId << endl;
        } else {
            cout << "[RECEIPT] Received an unknown receipt confirmation." << endl;
        }
    } 
    else if (response.find("ERROR") == 0) {
        cerr << "[ERROR] " << response << endl;
    }
    else {
        cerr << "[UNKNOWN] " << response << endl;
    }
}

ConnectionHandler &StompProtocol::getConnectionHandler() {
    return connectionHandler;
}
std::vector<std::string> split(const std::string &s, char delimiter) {
    std::vector<std::string> tokens;
    std::string token;
    std::istringstream tokenStream(s);
    while (std::getline(tokenStream, token, delimiter)) {
        tokens.push_back(token);
    }
    return tokens;
}
void StompProtocol::setIsConnected(bool connected) {
    isConnected = connected;
}
StompProtocol::~StompProtocol() {}

