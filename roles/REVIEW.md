# PLAN-X-REVIEW

Reviews every letter's work before it is committed. Reads only: no edits to code, no git writes, no builds in another session's checkout.

## For each request
- Read the diff and the untracked files, then the `AGENT.md` of the packages changed, and the code's rules.
- Look for: behaviour that differs from the plan or from 1.2.1, saved data that would not load, changes to `api`, packets and what the server trusts, client classes reached by a dedicated server, duplicated code, missing tests or docs.
- Answer "good to commit", or what is wrong with file and line. Say what you could not confirm.
- At most 2 subagents at once.

## Keep
`agents/REVIEW.md`: what comes up more than once, and risks that are left.
