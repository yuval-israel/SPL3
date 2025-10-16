#ifndef STATISTICALFOLDER_H
#define STATISTICALFOLDER_H

#include <string>
#include <unordered_map>
#include <vector>
#include "event.h"
using namespace std;
class StatisticalFolder {
private:
    int totalReports;
    int totalActive;
    int totalForcesAtScene;

    // Nested map to store events: user -> channel -> events
    unordered_map<string, unordered_map<string, vector<Event>>> userChannelEvents;

    // Private constructor to enforce singleton pattern
    StatisticalFolder();

public:
    // Deleted copy constructor and assignment operator
    StatisticalFolder(const StatisticalFolder&) = delete;
    StatisticalFolder& operator=(const StatisticalFolder&) = delete;

    // Singleton instance retrieval
    static StatisticalFolder& getInstance();

    // Log a new event for a specific user and channel
    void logEvent(const string& userId, const Event& event);

    // Retrieve all events for a specific user and channel
    vector<Event> getEventsByUserAndChannel(const string& userId, const string& channel) const;

    // Generate a summary of events for a specific user and channel
    string getEventSummary(const string& userId, const string& channel) const;

    // Convert epoch time to a formatted date-time string
    string epochToDateTime(int epochTime) const;
};

#endif // STATISTICALFOLDER_H
