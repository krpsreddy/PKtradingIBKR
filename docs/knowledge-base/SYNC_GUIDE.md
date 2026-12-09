> **DRAFT for review — not committed.**
> Primary record = **Windows** (`F:\pk-research\`, `F:\pk-pkj025\`, `F:\pk-pine-research\`, `F:\pk-pkj025-evidence\`). Source codes (WJ, HO, R, PR, EV, KN ...) are defined in `SOURCE_INDEX.md` section 0. Storage and sync policy: `SYNC_GUIDE.md`.
> Scanner patterns RS1 and RS2 are **UNPROVEN** (earlier docs call them VALIDATED; see `PK_TRADING_CURRENT_STATUS_AND_ROADMAP.md` section 6).

# PK Trading Knowledge Base: Sync Guide (hybrid policy)

## 1. Policy (PK, 2026-12-08)
| Area | Rule |
|---|---|
| Windows | Primary research workspace **and** primary editing location. Research folders, datasets, screenshots, temp files and intermediate outputs stay on Windows and never go to GitHub |
| GitHub | Permanent knowledge base: lightweight Markdown only, in `docs/knowledge-base/` |
| Mac | Mirror. Gets the same commit by `git pull` |
| Approval | No `git add`, `commit` or `push` until PK has reviewed and approved |

## 2. Where it lives
| Item | Value |
|---|---|
| Windows working copy | `F:\pk-pkj025` (worktree of `F:\pktradingIBKR`) |
| Branch | `feature/pkj025-daily-swing` (the branch the handoff names canonical) |
| Remote | `origin https://github.com/krpsreddy/PKtradingIBKR.git` |
| Mac working copy to pull into | `/Users/pk/IdeaProjects/pk-pkj025` (same branch, same head 6aba699) |
| Why not `F:\pktradingIBKR` | Stale: branch `phase-181-paper-execution-research` at 6006c6f (2026-05-26), 437 changed entries |
| Alternative | Mac `/Users/pk/IdeaProjects/pktradingIBKR` (on `backup/mac-flutter-wip-2026-12-08`): not canonical |

## 3. Flow
```mermaid
flowchart LR
  A[Edit on Windows<br/>F:\pk-pkj025\docs\knowledge-base] --> B[PK reviews]
  B -->|approves| C[git add docs/knowledge-base only]
  C --> D[commit + push origin feature/pkj025-daily-swing]
  D --> E[Mac: git pull in pk-pkj025]
  E --> F[Same commit check]
```

## 4. Same-commit check
| Step | Command |
|---|---|
| Windows | `git -C F:\pk-pkj025 rev-parse HEAD` |
| Mac | `git -C /Users/pk/IdeaProjects/pk-pkj025 rev-parse HEAD` |
| Files | SHA256 of each of the 8 files must match (`Get-FileHash -Algorithm SHA256` / `shasum -a 256`) |

## 5. Recording rule
After PK reviews a result: every completed research task, experiment (including failures and rejections), major implementation and important decision is recorded in the matching document (Register RR-nnn, Journal PKJ-nnn, Implementation/Development History, Status and Roadmap). No unverified conclusions. Missing data = NOT AVAILABLE. Windows-only journal entries PKJ-042..048 are never overwritten by an older copy.

## 6. Never commit
Datasets and CSV/price files, `.venv`, `data`, `data_long`, `out`, screenshots, temporary or scratch files, partial/unreviewed research outputs, `pin.txt`, `session_secret.txt`, `.env`, `application-local.properties`, `settings.json`, `*.dump`, credentials of any kind, `.bak-*` files. The full audit stays in `F:\pk-research\knowledge_base_draft\`, not in `docs/`.

## 7. Draft copies today
| Location | Note |
|---|---|
| `F:\pk-pkj025\docs\knowledge-base\` | The 8 files proposed for commit (untracked until approved) |
| `F:\pk-research\knowledge_base_draft\` | Windows draft + the full `00_AUDIT_AND_GAPS.md` (never committed) |
| Mac `/Users/pk/IdeaProjects/pktradingIBKR/docs/knowledge-base/` | **Older draft (different content).** It is untracked and was not deleted. If that tree ever checks out the branch containing the committed `docs/knowledge-base/`, git will refuse to overwrite it: move it aside first, with PK's OK. A pull inside `/Users/pk/IdeaProjects/pk-pkj025` is not affected (no such folder there) |

Note: PK's policy lists 7 files; an 8th, `PK_TRADING_DEVELOPMENT_HISTORY.md`, was added on PK's later instruction.
