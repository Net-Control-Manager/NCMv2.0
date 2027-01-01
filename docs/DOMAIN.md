## Domain Model

> Relationships only. Fields, enum values and validation live in feature specs.
> Source: NCMv2.0 database diagram (tentative). Items marked ❓ are unresolved — see "Open questions".

### Overview (how the clusters connect)

```mermaid
erDiagram
    GROUP ||--o{ NET_TEMPLATE : owns
    GROUP |o--o{ NET : hosts
    USER ||--o{ NET : owns
    NET ||--o{ NET_ENTRY : has
    STATION ||--o{ NET_ENTRY : "checks in via"
    NET ||--o{ NET_TIMELINE_ENTRY : logs
    USER |o--o| STATION : "is linked to (ham)"
    USER |o--o| STATION : "is linked to (GMRS)"
    NET |o--o{ NET : "parent of (subnets)"
```

### Nets cluster

```mermaid
erDiagram
    NET }o--|| NET_TYPE : "is a"
    NET }o--o| GROUP : "hosted by"
    NET ||--o{ NET_ENTRY : has
    NET ||--o{ NET_TIMELINE_ENTRY : logs
    NET ||--o{ NET_POI : has
    NET ||--o{ NET_ACL_ENTRY : grants
    NET ||--o{ NET_ROLE_PERMISSION : defines
    NET |o--o{ NET : "parent of"
    NET_ENTRY }o--|| STATION : for
    NET_ACL_ENTRY }o--|| STATION : "grants to"
    NET_TIMELINE_ENTRY }o--|| STATION : "actor"
    NET_TIMELINE_ENTRY }o--o| STATION : "station affected"
    NET_POI }o--|| USER : "added by"
```

- **Net** — one radio net session. Owned by a User; hosted by a Group (optional — an individual may host). May be a subnet of one parent Net.
- **NetType** — category of net (e.g. SKYWARN, public service). System-wide, or custom and owned by a User.
- **NetEntry** — one Station's participation in one Net: its role, mode, status, traffic and current location in that net.
- **NetTimelineEntry** — one immutable log line in free text: the Station that physically entered it (actor) and, optionally, which station it was about. Nobody can log on another station's behalf.
- **NetPOI** — a point or region on this net's map.
- **NetACLEntry** — edit rights given to a specific Station in a specific Net.
- **NetRolePermission** — edit rights given to every Station holding a given net role (e.g. all LOGGERs) in a Net.

### Stations & Users cluster

```mermaid
erDiagram
    USER |o--o| STATION : "is linked to (ham)"
    USER |o--o| STATION : "is linked to (GMRS)"
    USER }o--o{ GROUP : "manager of"
```

- **Station** — a callsign identity and the thing that acts in nets with a ham or GMRS license. Its id is the FCC ID, so a new holder of an old callsign is a new Station, and the old one is deactivated. A callsign is unique among active Stations. Unlicensed participants are temporary Stations in a separate table, tied to their session token. They end after 7 days or at sign-out, and are then marked deleted, never erased (A2.5). If the FCC gives a licensee a new callsign with a new license, the old Station points to the new one, so its history stays with the person (A2.6). Holds contact info and free-text EmComm credentials (certifications, not login data). A Station can act in a net without a User account, identified by a browser cookie.
- **User** — a login account (email + password) for everyday use. Optionally linked to one ham Station and one GMRS Station.
- **Admin** — a separate login account (email + password + required 2FA) for administering the app. Never a User with extra rights, and never linked to a Station.

### Groups cluster

```mermaid
erDiagram
    GROUP }o--|| GROUP_TYPE : "is a"
    GROUP ||--o{ GROUP_MANAGER : has
    GROUP ||--o{ GROUP_MANAGER_INVITATION : has
    GROUP ||--o{ GROUP_FREQUENCY : has
    GROUP ||--o{ ROLL_CALL : owns
    GROUP_MANAGER }o--|| USER : is
    GROUP_FREQUENCY }o--|| BAND : "on"
    NET_TEMPLATE }o--o{ BAND : "uses"
    NET_TEMPLATE }o--o| ROLL_CALL : "uses"
    GROUP ||--o{ NET_TEMPLATE : owns
    GROUP ||--o{ GROUP_POI : owns
    GROUP ||--o{ GROUP_POI_TYPE : defines
    GROUP ||--o{ GROUP_PREAMBLE : owns
    GROUP ||--o{ GROUP_CLOSING : owns
    GROUP_POI }o--|| GROUP_POI_TYPE : "is a"
    NET_TEMPLATE }o--|| NET_TYPE : "uses"
```

- **Group** — an organization that hosts nets (club, ARES/RACES, SKYWARN chapter…).
- **GroupManager** — a User who may edit the Group and add other managers. All have equal rights.
- **GroupManagerInvitation** — an email address that was invited to manage the Group. Ends after 7 days.
- **GroupType / Band** — default entries managed by Admins, or custom ones owned by a User, like NetType.
- **GroupFrequency** — a frequency the Group often uses, on a Band.
- **RollCall** — an ordered list of callsigns. A NetTemplate may use one.
- **NetTemplate** — reusable starting settings for a group's nets.
- **GroupPOI / GroupPOIType** — saved map items and the group's own icon categories; loaded into the group's nets automatically.
- **GroupPreamble / GroupClosing** — saved scripts the NCO reads at the start and end of a net.

### Reference data (system-wide)

```mermaid
erDiagram
    SYSTEM_POI }o--|| SYSTEM_POI_TYPE : "is a"
```

- **SystemPOI / SystemPOIType** — map items shown in every net (e.g. repeaters), managed by Admins.
- **WeatherAlert** — an NWS alert with type, time window and polygon. Not linked to nets; matched to them by location.

### Enumerations (values defined in specs)
`entry_role`, `entry_mode`, `entry_status`, `entry_traffic`, `net_acl_level`, `alert_type`.

### Relationship rules

| Relationship | Cardinality | Rule |
|---|---|---|
| Net → NetEntry | 1 to many | A callsign appears at most once among a net's **open** entries ❓ (re-check-in: see open questions) |
| Net → Net (subnet) | 0..1 parent, many children | One level deep only ❓. A subnet cannot outlive its parent's close. |
| NetTimelineEntry | append-only | Never updated or deleted. Corrections are new entries. |
| Net → NetPOI, Group → GroupPOI etc. | 1 to many | Soft-deleted (`isDeleted`), never removed, because timeline/ICS history may refer to them. |
| User → Station | 0..1 to 0..1, twice | One optional link to a ham Station and one to a GMRS Station. A Station is claimed by at most one User; claim requires the address on the FCC license (A2.5). |
| Station edit rights in a Net | via NetACLEntry **or** NetRolePermission | Effective rights = the higher of the two. |
| Group → NetTemplate | 1 to many | A template belongs to exactly one group. |
| Group → Net | 0..1 to many | A group's POIs, preambles, closings and templates are available to nets it hosts. |
| Authentication | User and Admin only | They are separate accounts. Stations never have passwords. Edit rights belong to the Station, whether it's acting through a logged-in User or a browser cookie. |
| WeatherAlert ↔ Net/Station | none stored | Relevance is computed from location at runtime. |

### Future constraints (don't block)
- Timeline entries are free text for now. ICS form generation and statistics may later need a structured action type, so don't build anything that prevents adding a type column later.

### Open questions (resolve before speccing the affected features)
1. **User ↔ Group.** Decided (owner, 2026-12-31): a Group has one or more managers with equal rights (GroupManager). There is no other membership.
2. **Non-ham Stations.** Are they permanent Station rows, or valid only in one net? Callsigns "unique to that net" implies net-scoped. Decided (owner, 2026-12-28 and 2026-12-29): they are temporary, in a separate table, and only marked deleted, so a NetEntry or timeline entry can keep referring to them. Permanent ones may come around milestone C.
3. **Re-check-in.** After checking out, does a station get a new NetEntry or reopen the old one?
4. **Location.** NetEntry holds one current location, but APRS and GPS (future) need history. Keep the current location on NetEntry and add a location-history table later?
5. **Not yet modeled:** announcements, inter-net messages/ICS 213, generated ICS forms, `isPreBuilt` meaning, and the v1.0 APRS/FCC/agenda/event tables noted in the diagram's errata.
6. Remove `Net.netEntries[]` and `Net.timelineEntries[]` from the model. They duplicate the FK on the child and aren't separate data.