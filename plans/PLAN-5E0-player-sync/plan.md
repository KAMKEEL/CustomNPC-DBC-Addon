---
id: PLAN-5E0
title: Player data on clients
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-30
started: 2026-12-30
finished: 2026-12-31
superseded-by:
parent: PLAN-5
depends-on: [PLAN-5A, PLAN-5B, PLAN-5C, PLAN-5D]
touches: [core/player, dbc/network]
---
# 5E0 Player data on clients

**Notes:** Merged into `phase-5` and reviewed by the owner on 2026-12-31.
**Depends on:** 5A to 5D, reviewed (approved by the user on 2026-12-30)
**Branch:** `p5/player-sync`

## Milestones
1. ✅ Store listener
2. ✅ Player data packet
3. ✅ Unit and game checks

## Goal
Clients know what players own and have selected.

## Why
5C sends records only. Outlines need others to see a player's choice, and 5D's skill menu and DBC's mind display need the player's own data.

## Work
- A change listener on `core/player/PlayerStore`, also fired on reload.
- One packet, server to client only, added at the end of the packet enum:
  - to the player: everything they own and have selected;
  - to everyone: what others can see, which is what is selected.
- Sent on change, and on login: the player who joins also gets the selection of everyone already online. Clients keep it by UUID, emptied on connect, so no tracking, respawn or dimension handlers are needed.

## Test
- Unit tests for the listener and the message.
- In the game: a joined client receives its data. With no second client in the fixtures, what a later joiner gets is unit tested.
- `combat.sh`, `suite.sh` and the world test unchanged.

## Done when
- A client has the data after login, a change and a reload.

## Result
- `core/player`: `PlayerSharing` decides who is told what, `PlayerMessages` and `PlayerMirror` carry it; `PlayerStore.listen` reports saves and reloads. `dbc/network/PlayerSync` and `PlayersPacket` send it.
- A client's own data is `Content.CLIENT_PLAYERS.own()`: on an offline server its UUID there can differ from the one it has for itself.
- Checked in the game: a joined client gets its data after a change and at a second login. Reload and what a later joiner gets are unit tested only, since no reload command exists until 5E1 and the fixtures have one client.
