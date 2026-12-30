# 5E0 Player data on clients

**Status:** In progress (somehussar).
**Depends on:** 5A to 5D, reviewed (approved by the user on 2026-12-30)
**Branch:** `p5/player-sync`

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
