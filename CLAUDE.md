## Agent skills

### Issue tracker

Issues live in Linear, team `SWE`, and are managed through the Linear MCP server. See `docs/agents/issue-tracker.md`.

### Triage labels

Default vocabulary: needs-triage, needs-info, ready-for-agent, ready-for-human, wontfix. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

## Branches

`main` is the only long-lived branch. There is no `master`.

- Make each feature branch from `main`.
- Merge each feature branch back into `main`.
- Keep one topic on each branch. For example, do not put agent setup commits on a UI branch.
