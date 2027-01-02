# NPCDBC plan library

The plans of this project and their history. This branch holds no code. The code and its rules are on the code branches, starting with `AGENT.md` there.

## Get it
One checkout per computer, beside the code, shared by every session:

```
git fetch origin plans && git worktree add ../npcdbc-plans plans
```

## Where to look
| File | Holds |
| --- | --- |
| [`INDEX.md`](INDEX.md) | Every plan with status, owner and dates. Generated, don't edit |
| [`open-checks.md`](open-checks.md) | Merged work nobody has tried |
| `plans/<id>-<name>/plan.md` | One plan |
| `plans/<id>-<name>/agents/<ROLE>.md` | What that session learned and must hand over |
| [`roles/`](roles/) | What a [MAIN](roles/MAIN.md), a [letter](roles/ITEM.md) and a [REVIEW](roles/REVIEW.md) session do |

CrystalGUI and CrystalGraphics, with all their docs, are in `reference/` of the code checkout, to read and never to change; its `AGENT.md` says how.

## What gets a plan
A medium or large feature that needs engineering design. Small fixes and decisions don't; a decision that binds later work goes into the code's `DECISIONS.md`.

## A plan
`python tools/plans.py new <id> <name> "<title>"` makes one (`py` where `python` only opens the Microsoft Store). Ids: the phase number (`PLAN-6`), a part of it with a letter (`PLAN-6A`, with `parent: PLAN-6`), `PLAN-0` for the workflow itself, otherwise the next free number from 10.

| Field | Value |
| --- | --- |
| `id`, `title` | |
| `status` | `planned`, `started`, `superseded` or `finished` |
| `owner` | The person who decides |
| `agent` | The session that owns the file, such as `PLAN-6-MAIN` |
| `created`, `started`, `finished` | `YYYY-MM-DD` |
| `superseded-by` | The id that replaced it |
| `parent`, `depends-on` | Ids |
| `touches` | Packages or folders it changes, so two MAINs notice an overlap |

After the introduction comes `## Milestones`: every step the agent will take, numbered. `⬜` is open, `✅` is done and checked. What could not be tried is listed in `open-checks.md`. Then what the plan needs: items, decisions, result.

## Working here
- **Claim** a plan by setting `agent`, `status: started` and `started`, then commit and push before other work. If the push is refused, pull and look again.
- Before starting, compare your `touches` with the started plans in the index. On an overlap, ask the owner.
- Commit only your own files, by name (`git add` new ones first, also by name): `git commit -m "..." -- plans/PLAN-6-migration INDEX.md`. The checkout is shared, so never `git add -A`, `reset`, `stash` or switch branches here. If git reports a lock file, another session is committing: wait a moment and try again.
- After changing frontmatter or milestones: `python tools/plans.py index`, then `check`.
- A conflict in `INDEX.md` is solved by running `index` again.
- This repository is public. Some security findings are deliberately not written in it: that holds here too.
