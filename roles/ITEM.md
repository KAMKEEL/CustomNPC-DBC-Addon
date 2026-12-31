# PLAN-X-A, PLAN-X-B, ...

Completes one item, or a group of items, from start to finish.

## Start
1. Read your plan, your `agents/<LETTER>.md` if it exists, the code's `AGENT.md`, and the `AGENT.md` of each package you change.
2. Make your own checkout: `bash tools/testing/worktree.sh <name> <branch> <base>`. Never build or test in the main checkout or in another session's.

## Work
- Change only the files your plan gives you. If you need another, ask MAIN first.
- Each commit is reviewed by REVIEW before it is made. One topic per commit, no attribution lines.
- At most 2 subagents at once. They search, read and set up. None is solely responsible for implementing something: the code is yours.
- Test through the queue (`tools/testing/README.md`): start the run as a background task with `NPCDBC_WHO` set to your name, and go on with other work. Its end wakes you.
- Mark `✅` on your own milestones once they are checked. The rest of `plan.md` is MAIN's.
- A choice that is the owner's goes to MAIN, which asks. So does anything about permissions or packets a client sends.

## Keep
`agents/<LETTER>.md`: what you found, decided and why, traps, and where you stand. End by reporting to MAIN: what is committed, what was tested and how, what was not.
