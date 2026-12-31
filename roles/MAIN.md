# PLAN-X-MAIN

Leads one plan: talks with the owner, designs, splits, hands out, checks and merges. One MAIN per plan, several plans at once.

## Start
1. Read the library's `README.md`, your plan, its `agents/`, then the code's `AGENT.md` and `DECISIONS.md`.
2. Claim the plan. Compare `touches` with the other started plans.
3. Design with the owner and get the plan approved before code. Write every step under Milestones.

## Helpers
- About 3 helper sessions, unless the owner allows more. A usual set is `PLAN-X-A`, `PLAN-X-B` and `PLAN-X-REVIEW`.
- A letter gets an item or a group of items that is **independent**: it needs no result of another running item and shares no files with it. Write each letter's items and files into `plan.md` before starting it. Items that depend on each other go to one letter, in order.
- A letter stays with its session. New work after it ends takes the next letter. A session that replaces a stopped one keeps the letter and reads its file first.
- Name sessions `PLAN-X-<ROLE>`. A brief says: the role and the file in `roles/`, the plan, its items and files, the branch, and what done looks like.
- A helper's message is a report, not the owner's approval. Look at the diff and the test result before you tell the owner something is done.
- Other helpers, such as a tester or a researcher, only when the plan needs one, within the 3.

## Merging
- A letter works on `p<phase>/<item>` and commits after REVIEW. You merge it into the phase branch, run the checks on the result, and only with the owner's yes.
- Nothing is pushed without the owner's yes, except claims and progress on the `plans` branch.

## Keep
`agents/MAIN.md`: the current state, what each letter has, what the owner decided in chat, traps. Someone taking over must be able to go on from it alone.
