# Issue tracker: Linear

Issues and specs for this repo live in Linear. Use the Linear MCP server tools for all operations. Do not use `gh issue`.

- Workspace: `yigit-unlu-laboratuvari`
- Team: `SWE` (Yazılım Mühendisliği). Issue identifiers look like `SWE-42`.

## Conventions

- **Create an issue**: `save_issue` in team `SWE`, with a title and a markdown description.
- **Read an issue**: `get_issue` by identifier, then `list_comments` for its comments.
- **List issues**: `list_issues` for team `SWE`, filtered by label or state.
- **Comment**: `save_comment` on the issue.
- **Apply / remove labels**: `save_issue` with the new label set. Use the strings in `docs/agents/triage-labels.md`.
- **Create a missing label**: `create_issue_label` in team `SWE`. The triage labels do not exist yet. Make each one the first time a skill needs it.
- **Close**: move the issue to a completed or canceled state (`list_issue_statuses` gives the names), with a comment that gives the reason.

If the Linear MCP tools are not available, stop and tell the user to connect the Linear connector.

## When a skill says "publish to the issue tracker"

Create a Linear issue in team `SWE`.

## When a skill says "fetch the relevant ticket"

Run `get_issue` by identifier, then `list_comments`.

## Wayfinding operations

Used by `/wayfinder`. The **map** is a single issue with **child** issues as tickets.

- **Map**: one issue with the label `wayfinder:map`, holding the Notes / Decisions-so-far / Fog body.
- **Child ticket**: a Linear sub-issue of the map (set its parent to the map). Labels: `wayfinder:<type>` (`research`/`prototype`/`grilling`/`task`). Once claimed, the ticket is assigned to the driving dev.
- **Blocking**: Linear "blocked by" relations. A ticket is unblocked when every blocker is completed or canceled.
- **Frontier query**: list the open sub-issues of the map. Drop any with an open blocker or an assignee. The first in map order wins.
- **Claim**: assign the ticket to the user (`me`). This is the first write of the session.
- **Resolve**: comment the answer, move the issue to a completed state, then add a link and summary to the map's Decisions-so-far.
