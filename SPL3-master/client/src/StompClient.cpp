#include "../include/StompProtocol.h"
#include <thread>
#include <atomic>
#include <iostream>
using namespace std;
atomic<bool> running(true);
#include <mutex>
mutex connectionMutex;
mutex eventsMutex;
mutex frameMutex;
bool loggedIn = false;
condition_variable connectCond;
bool frameWait = false;
condition_variable frameCond;
void serverListener(StompProtocol &stompProtocol) {
    while (running) {
        unique_lock<std::mutex> lk{connectionMutex};
        connectCond.wait(lk, [] { return loggedIn;});
        string response;
            if(!stompProtocol.getConnectionHandler().getFrameAscii(response, '\0')) {
            cerr << "Server connection lost. Exiting listener..." << endl;
            loggedIn = false;
            stompProtocol.getConnectionHandler().close();
        }
        if (frameWait){
            lock_guard<std::mutex> lock{frameMutex};
            stompProtocol.handleServerResponse(response, eventsMutex);
            frameWait = false;
            frameCond.notify_all();
    }
        else {
            stompProtocol.handleServerResponse(response, eventsMutex);
        }
    }     
}

void keyboardInputHandler(StompProtocol &stompProtocol) {
    while (running) {
        cout << "Enter command: ";
        string input;
        getline(cin, input);

        if (input.empty()) {
            continue;
        }

        stompProtocol.processCommand(input, connectionMutex, eventsMutex, frameMutex, loggedIn, connectCond, frameWait, frameCond);
    }
}

int main(int argc, char *argv[]) {
    if (argc < 3) {
        cerr << "Usage: " << argv[0] << " host port" << endl;
        return -1;
    }

    string host = argv[1];
    short port = atoi(argv[2]);

    // Initialize connection handler
    ConnectionHandler connectionHandler(host, port);
    if (!connectionHandler.connect()) {
        cerr << "Cannot connect to " << host << ":" << port << endl;
        return 1;
    }
    
    // Initialize STOMP protocol
    StompProtocol stompProtocol(connectionHandler);
    
    // Start threads
    thread serverThread(serverListener, ref(stompProtocol));
    thread keyboardThread(keyboardInputHandler, ref(stompProtocol));

    // Wait for threads to finish
    serverThread.join();
    keyboardThread.join();

    connectionHandler.close();
    cout << "Client shutdown complete." << endl;

    return 0;
}
