# Net Control Manager - Roadmap

## Current Focus
**Milestone:** M.A2 - Users, Stations, & Auth
**Feature:** A2.5, A2.6 and A2.7, in one development cycle (build order in `TASKS.md`)
**Spec:** `docs/specs/M.A2/A2.5-user-station-claim.md`, `docs/specs/M.A2/A2.6-user-station-management.md`, `docs/specs/M.A2/A2.7-admin-portal.md`
**Sprint Tasks:** `TASKS.md`

Status Key:  `planned -> specced -> in progress -> done` (`later` = not scheduled)

## M.A1 - Foundation
| Code | Feature              | Status      | Notes |
|------|----------------------|-------------|-------|
| A1.1 | Docker Architecture  | done        | Built, reviewed and review fixes done (`A1-review-fixes.md`) |
| A1.2 | Project Architecture | done        | Built, reviewed and review fixes done (`A1-review-fixes.md`) |
| A1.3 | Email Notifications  | done        | Backend only: the keys endpoint and page are built in A2.1 (owner, 2026-12-28). No email can be sent until a key can be entered |

## M.A2 - Users, Stations, & Auth
| Code | Feature                 | Status  | Notes |
|------|-------------------------|---------|-------|
| A2.1 | Spring Security Setup   | done | Includes the External Service Keys endpoint and page |
| A2.2 | User Accounts           | done |       |
| A2.3 | FCC License Data Import | in progress | Built and reviewed; the owner's checks are open (TASKS.md) |
| A2.4 | FCC / Station Sync      | in progress | Built and reviewed; the owner's checks are open (TASKS.md) |
| A2.5 | User Station Claim      | in progress | Built and reviewed (REVIEW.md); the owner's checks are open (TASKS.md) |
| A2.6 | User Station Management | in progress | Built and reviewed (REVIEW.md); the owner's checks are open (TASKS.md) |
| A2.7 | Admin Portal Build-Out  | in progress | Built and reviewed (REVIEW.md); the owner's checks are open (TASKS.md) |

## M.A3 - Groups
| Code | Feature                  | Status  | Notes |
|------|--------------------------|---------|-------|
| A3.1 | Groups                   | planned |       |
| A3.2 | Group POIs               | planned |       |
| A3.4 | Group Preambles/Closings | planned |       |

## M.A4 - Net Console Backend
| Code    | Feature                         | Status    | Notes   |
|---------|---------------------------------|-----------|---------|
| A4.1    | Nets                            | planned   |         |
| A4.2    | Net ACL                         | planned   |         |
| A4.3    | Net Timeline                    | planned   |         |
| A4.4    | Console Live Updates            | planned   |         |
| A4.5    | Station Geocoding               | planned   |         |
| A4.6    | Net Announcements               | planned   |         |
| A4.7    | PAR Checks                      | planned   |         |

### Future-Proofing Notes
- In future updates, the console will receive live alerts from other parts of the app (eg: if one NCO sends an ICS 213 to another net's NCO).  Do not develop this now, but allow for realtime messaging between nets in the future.

## M.A5 - Net Console UI
| Code    | Feature                         | Status    | Notes   |
| ------- | ------------------------------- | --------- | ------- |
| A5.1    | Net Console General UI          | planned   |         |
| A5.2    | Active Stations Tab             | planned   |         |
| A5.3    | Active Stations Interactivity   | planned   |         |
| A5.4    | Net Info Tab                    | planned   |         |
| A5.5    | Net Timeline Tab                | planned   |         |
| A5.6    | Station Check-In                | planned   |         |
| A5.7    | Command Terminal                | planned   |         |
| A5.8    | Net Edit Dialog                 | planned   |         |
| A5.9    | Net Operators Dialog            | planned   |         |
| A5.10   | Net Reports Dialog              | planned   |         |
| A5.11   | Net Close Dialog                | planned   |         |
| A5.12   | Net Reopen Dialog               | planned   |         |
| A5.13   | PAR Check UI                    | planned   |         |

### Future-Proofing Notes
- Timeline entries will need to support links to external resources (eg: M.B2 - when a subnet is created & subsequently closed, the ICS 214 for the subnet will need to link from the parent timeline/214).

## M.A6 - Net Console Map
| Code | Feature             | Status  | Notes |
|------|---------------------|---------|-------|
| A6.1 | Net Mapping         | planned |       |
| A6.2 | Net Map Tab         | planned |       |
| A6.3 | Admin - System POIs | planned |       |
| A6.4 | Groups - Group POIs | planned |       |
| A6.5 | Nets - Net POIs     | planned |       |

### Future-Proofing Notes
- In future updates, weather radar and warning polygons will be displayed on the map.  Do not develop this now, but allow for these additions.

## M.A7 - ICS Form Generation
| Code  | Feature             | Status  | Notes |
|-------|---------------------|---------|-------|
| A7.1  | PDF Templating      | planned |       |
| A7.2  | ICS 214             | planned |       |
| A7.3  | ICS 205A            | planned |       |
| A7.4  | ICS 309             | planned |       |
| A7.5A | Inter-Net Messaging | planned |       |
| A7.5B | ICS 213             | planned |       |
| A7.6  | Net Participants    | planned |       |

## M.B1 - Net Statistics
| Code | Feature            | Status  | Notes |
|------|--------------------|---------|-------|
| B1.1 | The Usual Suspects | planned |       |
| TBD  |                    |         |       |

## M.B2 - Subnets
| Code | Feature                       | Status  | Notes |
|------|-------------------------------|---------|-------|
| B2.1 | Subnets                       | planned |       |
| B2.2 | Subnet Permissions Management | planned |       |
| B2.3 | Net Console UI                | planned |       |
| B2.4 | Parent Net ICS Linking        | planned |       |

## M.B3 - APRS Integration
| Code | Feature                    | Status  | Notes |
|------|----------------------------|---------|-------|
| B3.1 | APRS API Integration       | planned |       |
| B3.2 | Station Location Interface | planned |       |

### Future-Proofing Notes
- Station Location Interface should be a generic user live-location interface which can be used by M.B4 location upgrades.

## M.B4 - Station Location Upgrade
| Code | Feature              | Status      | Notes |
|------|----------------------|---------|-------|
| B4.1 | User Browser GPS     | planned |       |
| B4.2 | Nearest Cross-Street | planned |       |
| B4.3 | In-App Navigation    | planned |       |

## M.B5 - Live Weather Information
| Code | Feature                        | Status  | Notes |
|------|--------------------------------|---------|-------|
| B5.1 | NWS WX API Integration         | planned |       |
| B5.2 | Net Console Current Conditions | planned |       |
| B5.3 | Net Map - NEXRAD               | planned |       |
| B5.4 | Net Map - Warning Polygons     | planned |       |
| B5.5 | NCO - Alert Popups             | planned |       |
| B5.6 | NCO - Affected Station PAR     | planned |       |
| B5.7 | Station - Alert Notifications  | planned |       |

## M.C1 - Winlink Integration
| Code | Feature              | Status      | Notes |
|------|----------------------|---------|-------|
| C1.1 | System Email IO      | planned |       |
| C1.2 | NCO Outbound Winlink | planned |       |
| C1.3 | Inbound Winlink      | planned |       |