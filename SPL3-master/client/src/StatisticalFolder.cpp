#include "../include/StatisticalFolder.h"
#include <sstream>
#include <iomanip>
using  namespace std;
StatisticalFolder::StatisticalFolder() : totalReports(0), totalActive(0), totalForcesAtScene(0), userChannelEvents() {
    // Constructor initializes the statistics counters to zero
}

StatisticalFolder& StatisticalFolder::getInstance() {
    static StatisticalFolder instance; // Guaranteed to be created once and thread-safe
    return instance;
}

// Log a new event for a specific user and channel
void StatisticalFolder::logEvent(const string& userId, const Event& event) {
    userChannelEvents[userId][event.get_channel_name()].push_back(event);
    totalReports++;
    map<string, string> generalInformation = event.get_general_information();
    auto it = generalInformation.find("active");
    if (it != generalInformation.end()) {
        string isActive = it->second;
        if (isActive == "true") {
            totalActive++;
        }
    }
    auto its = generalInformation.find("forces arrival at scene");
    if (its != generalInformation.end()) {
        string isAtScene = its->second;
        if (isAtScene == "true") {
            totalForcesAtScene++;
        }
    }


}


// Generate a summary of events for a specific user and channel
string StatisticalFolder::getEventSummary(const string& userId, const string& channel) const {
    ostringstream summary;

    auto events = getEventsByUserAndChannel(userId, channel);
    if (events.empty()) {
        summary << "No events found for user: " << userId << " in channel: " << channel << "\n";
        return summary.str();
    }
    summary << "Channel " << channel << "\n";
    summary << "Stats:\n";
    summary << "Total: " << totalReports << "\n";
    summary << "active: " << totalActive << "\n";
    summary << "forces arrival at scene: " << totalForcesAtScene << "\n\n";
    summary << "Event Reports:\n\n";

    int reportIndex = 1;
    for (const auto& event : events) {
        summary << "Report " << reportIndex++ << ":\n";
        summary << "City: " << event.get_city() << "\n";
        summary << "Date Time: " << epochToDateTime(event.get_date_time()) << "\n";
        summary << "Event Name: " << event.get_name() << "\n";
        summary << "Description: " << event.get_description().substr(0, 27)
                << (event.get_description().length() > 27 ? "..." : "") << "\n\n";
    }

    return summary.str();
}
string StatisticalFolder::epochToDateTime(int epoch) const{
    std::time_t time = static_cast<std::time_t>(epoch);
    std::tm *timeinfo = std::localtime(&time);

    std::ostringstream oss;
    oss << std::setfill('0')
        << std::setw(2) << timeinfo->tm_mday << "/"
        << std::setw(2) << (timeinfo->tm_mon + 1) << "/"
        << (timeinfo->tm_year + 1900) << "_"
        << std::setw(2) << timeinfo->tm_hour << ":"
        << std::setw(2) << timeinfo->tm_min;
    return oss.str();
}


vector<Event> StatisticalFolder::getEventsByUserAndChannel(const string &user, const string &channel) const {
    auto userIt = userChannelEvents.find(user);
    if (userIt != userChannelEvents.end()) {
        auto channelIt = userIt->second.find(channel);
        if (channelIt != userIt->second.end()) {
            return channelIt->second;
        }
    }
    return {}; // Return an empty vector if no events found
}
