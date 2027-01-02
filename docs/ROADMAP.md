# Net Control Manager - Roadmap

## Current Focus
**Milestone:** M.A3 - Groups
**Feature:** A3.7 Admin: Group Management is built, its review is open. A3.1 to A3.5 are done. A3.6 comes with M.A6.
**Spec:** `docs/specs/M.A3/A3.7-admin-group-management.md`; the sprints and their order are in `docs/specs/M.A3/A3-sprint-plan.md`
**Sprint Tasks:** `TASKS.md`, set up at the start of each sprint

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
| A2.5 | User Station Claim      | done | Not fully tested: no claim with a real FCC license has succeeded yet (TASKS.md, Follow-ups) |
| A2.6 | User Station Management | done | Through the API only; its page comes with the UI milestone |
| A2.7 | Admin Portal Build-Out  | done |       |

## M.A2B - General UI Development
| Code  | Feature                 | Status  | Notes |
|-------|-------------------------|---------|-------|
| A2B.1 | General UI Development  | done | Built, reviewed and review fixes done. Two review findings wait for the owner (TASKS.md) |

## M.A3 - Groups
Sprint plan: `docs/specs/M.A3/A3-sprint-plan.md`

| Code | Feature                                  | Status  | Notes                                 |
|------|------------------------------------------|---------|---------------------------------------|
| A3.1 | Groups Backend                           | done | Built, reviewed and review fixes done. Tables and access check only: the endpoints come with A3.2 |
| A3.2 | Flow: Create a Group                     | done | Built, reviewed and review fixes done. "Manage Group" gets its link with A3.3 |
| A3.3 | Flow: Edit a Group                       | done | Built, reviewed and review fixes done |
| A3.4 | Flow: Create/Edit Net Template           | done | Built, reviewed and review fixes done |
| A3.5 | Flow: Create/Edit Group Preamble/Closing | done | Built, reviewed and review fixes done |
| A3.6 | Group POI Backend                        | planned | Tables and validation in A3.1, the rest in M.A6 |
| A3.7 | Admin: Group Management                  | in progress | Built, review open                    |

## M.A4 - Net Console
| Code  | Feature                       | Status  | Notes |
|-------|-------------------------------|---------|-------|
| A4.1  | Net Backend                   | planned |       |
| A4.2  | Net ACL                       | planned |       |
| A4.3  | Net Timeline                  | planned |       |
| A4.4  | Flow: Create Net              | planned |       |
| A4.5  | Flow: Edit Net                | planned |       |
| A4.6  | Flow: Station Check-In        | planned |       |
| A4.7  | Flow: Edit Operators          | planned |       |
| A4.8  | Feature: Stations Tab         | planned |       |
| A4.9  | Feature: Timeline Tab         | planned |       |
| A4.10 | Page Updates / Refresh        | planned |       |
| A4.11 | Station Ident / Status Checks | planned |       |
| A4.12 | Net Entry Edit Backend        | planned |       |
| A4.13 | Net Entry Edit Frontend       | planned |       |
| A4.14 | Command Terminal              | planned |       |
| A4.15 | Flow: Close Net               | planned |       |
| A4.16 | Flow: Reopen Net              | planned |       |
| A4.17 | Flow: Announcements           | planned |       |

### Future-Proofing Notes
- In future updates, the console will receive live alerts from other parts of the app (eg: if one NCO sends an ICS 213 to another net's NCO).  Do not develop this now, but allow for realtime messaging between nets in the future.
- Timeline entries will need to support links to external resources (eg: M.B2 - when a subnet is created & subsequently closed, the ICS 214 for the subnet will need to link from the parent timeline/214).

## M.A6 - Net Console Map
| Code | Feature             | Status  | Notes |
|------|---------------------|---------|-------|
| A6.1 | Net Mapping Backend | planned |       |
| A6.2 | Feature: Map Tab    | planned |       |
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