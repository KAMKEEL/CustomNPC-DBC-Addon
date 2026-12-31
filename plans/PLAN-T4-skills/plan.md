---
id: PLAN-T4
title: Skill cost and learning twice
status: finished
owner: somehussar
agent: unrecorded
created: 2026-12-29
started: 2026-12-29
finished: 2026-12-29
superseded-by:
parent: PLAN-4
depends-on: []
touches: [main]
---
# T4 Skill cost and learning twice

**Notes:** Done, tested 2026-12-29. DBC skills cost TP again; teaching by script or command stays free. `tryToProgressLevel` of a custom skill raises the level. "Learned twice": no path keeps two entries of a skill, and DBC refuses a known one. The likely cause, found by review, is fixed: a script handling `SkillEvent.Upgrade` that read the player reloaded their skills, so the TP was taken and the level stayed. Ask the owner whether that is what they saw.
**Noticed:** `DBCSkills.tryToProgressLevel` returns true when a script cancels, and `doesPlayerHaveSkill` of a DBC skill asks for the exact level. Both as in 1.2.1, not changed.
**Depends on:** nothing
**Branch:** `phase-4`

## Milestones
1. ✅ DBC skills cost TP again
2. ✅ Custom skill level-up fixed
3. ✅ Both in the combat report

## Goal
Learning a DBC skill costs its TP again, and no skill can be learned twice.

## Why
With CustomNPC+ a DBC skill is learned for free, since the event loses the cost. The owner also reported learning a skill more than once.

## Where to look
- `src/main/java/kamkeel/npcdbc/scripted/DBCPlayerEvent.java`: the constructor of `SkillEvent.Learn` never stores `cost`.
- `src/main/java/kamkeel/npcdbc/scripted/ScriptPlayerEvents.java` builds the event, and `src/dbc/java/kamkeel/npcdbc/mixins/late/impl/dbc/MixinJRMCorePacHanS.java` takes the TP.
- `src/main/java/kamkeel/npcdbc/constants/DBCSkills.java`: teaching by script or command posts the event with cost 0 and takes nothing. Leave that free unless the owner says otherwise.
- `CustomSkill.tryToProgressLevel(IPlayer, boolean)` unlearns the skill and returns false, instead of raising its level. Fix it too.
- `src/main/java/kamkeel/npcdbc/data/skill/CustomSkill.java` (`teachPlayerSkill`) and `CustomSkillContainer.java`.
- The double learning has not been reproduced, and it is not known whether a DBC or a custom skill was meant. Ask the owner how they got it if the code does not show it.

## Work
- Store the cost, with a changelog line. 2.0 only: 1.2.2 is not changed.
- Reproduce the double learning, then fix it in the current code. Phase 5D rebuilds skills, and keeps this rule.

## Test
- `combat.sh` before and after: the only differences are the TP now taken and your new cases. The fixture already records learning a DBC skill.
- A script that sets its own cost in the event is still obeyed.

## Done when
- Both behaviours are in the combat report.
