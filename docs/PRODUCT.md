# Net Control Manager (NCM)

## What It Is
NCM is a net logging app for amateur radio operators and emergency communications groups.  It is used in any situation where volunteer groups need to log the actions and track the locations of emergency volunteer units, track the location of units and resources, and transmit announcements to units in the field.  It is very similar to CAD (computer-aided dispatch) software, except the primary focus is on logging the activities of field units rather than receiving and dispatching calls for service.

## Who Uses It
1) Net Control Operators.  Net Control Operators (NCO's) operate a amateur radio net similar to a dispatcher operating an emergency radio frequency.  An NCO may often be assisted by a Logger who handles the logging in NCM while the NCO speaks on the radio.  NCOs (and their delegates; eg: Loggers) are the primary owners/editors of a net.
2) Ham Stations.  Ham stations are amateur radio operators who are participating in the net and whose actions are logged in NCM.  Ham stations have an FCC-issued callsign and are permanently in the database as a verified Ham station.  Ham stations may be given certain edit permissions in a given net.
3) Non-Ham Stations.  Non-Ham stations are individuals participating in a net whose actions are logged in NCM, but are not licensed by the FCC.  Non-Ham stations may exist in a net log simply to acknowledge their existence at the incident, or they may also speak on the radio under the authority of another ham's license.  Non-Ham stations may be given certain edit permissions in a given net.
4) Guests.  Guests are individuals who are not participating in a net but are browsing NCM.  Guests have zero access to edit any data on the app.
5) Admins.  Admins have certain superuser access rights to administrate the app.

## Glossary (use these exact terms in code and UI)
- **Net** - a session on an amateur radio frequency where radio operators connect and speak to each other, which is led by a Net Control Operator and activities are logged in a standardized format.  Nets may be initiated for emergency incidents, volunteer events, social chats, etc.  One event might have multiple nets if multiple teams of radio operators are working on separate tasks.
- **Station** - an individual who has joined a net.  Stations are typically radio operators, but may not be in the case of non-ham stations.  Every station in a given net must have a unique callsign.  Ham stations always have their FCC-issued callsign, and non-ham stations will be issued a callsign unique to that net.
- **NetEntry** - a station's check-in to a net.  The Net Entry tracks the station's status, location, notes, and any other details.
- **Group** - an organization (formal or informal) that hosts a net.  An individual user may host a net, but most nets will be hosted by a Group (eg: a ham radio club, an emergency management agency, or a SKYWARN chapter).
- **POI (Point of Interest)** - a geographic entry associated to a net.  POIs may be points (eg: repeater location, check-in table, tornado damage location) or regions (eg: search-and-rescue zones, prohibited areas, crowd control assignment areas).  Groups may have POIs saved that always load automatically into their own nets.
- **ICS Form** - a FEMA-regulated form that is filled out during or after a net.

## Data Model (this is a brief glimpse, NOT a specification)
**Nets**: Net, NetEntry, NetPOI, NetTimelineEntry, NetACLEntry
**Stations**: Station
**Users**: User, Station (FK), Group (FK)
**Groups**: Group, GroupType, NetTemplate, GroupPOI, GroupPreamble, GroupClosing
**Weather Alerts**: WeatherAlert, WeatherAlertType
**System POIs**: SystemPOI, SystemPOIType

## Feature Map
| Feature                  | Summary                                                                                                                         | Depends On                    | Status |
|--------------------------|---------------------------------------------------------------------------------------------------------------------------------|-------------------------------|--------|
| Users & Auth             | Authentication for users, sync for FCC station license info, and framework for giving access to non-ham stations                |                               |        |
| Cross-Device Support     | Full responsive & touch-friendly design for use on PCs, Tablets, and Smartphones                                                |                               |        |
| Net Console              | Page for managing/viewing an ongoing (or past) net.  Shows stations, log timeline, and other pertinent information              | Auth                          |        |
| Net Console Timeline     | Immutable timeline of every action taken in a net                                                                               | Net Console                   |        |
| Net Console Map          | Map of the net's stations and POIs.  Will eventually include "navigate to station/POI" capability and RepeaterBook integration. | Net Console                   |        |
| Groups                   | Creation & management of groups and their associated features (POIs, preambles, closings, net templates, etc)                   | Auth                          |        |
| Subnets                  | Subnets that are created and managed under a larger parent net                                                                  | Net Console                   |        |
| APRS Integration         | Integrate APRS for automatic station location reporting                                                                         | Net Console                   |        |
| ICS Form Generation      | Generate (either automatically or manually) a wide variety of FEMA ICS forms based on the net log entries                       | Net  Console                  |        |
| Net Statistics           | Various statistical reports about nets, groups, stations, etc                                                                   | Net Console, Groups           |        |
| Station Location Upgrade | Browser GPS tracking for logged-in stations, nearest-crossstreet display, etc                                                   | Net Console, APRS             |        |
| Live Weather Information | Uses user location to provide live weather alerts (warnings, etc), show live radar & polygons, automated PAR reminders, etc     | Net Console, Station Location |        |
| Public Net API           | Public API that exposes certain status information, such as whether a group has an active net, etc                              | Net Console, Groups           |        |

## Known Future Contraints (do not block these, but do NOT build these yet)
- Users who claim a station to their user account will need to verify ownership of that station callsign to claim the station.  Verification method TBD.