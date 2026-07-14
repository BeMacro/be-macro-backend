# Bare Repository Design

> Son güncelleme: 2026-07-12
> Status: Design Draft — implementation not started

---

## 1. Motivation

### Current Problem

`RepositoryCloner` clones repos to a temp directory on each sync using `CloneCommand`:

```
sync → clone full (non-bare) → extract data → delete temp dir
```

Costs per sync:
- **Network**: Full clone every time (all objects + refs)
- **Disk I/O**: Write all objects, then delete them
- **Time**: Proportional to repo size
- **Fragile**: Temp directory cleanup on crash

### Target State

```
initial sync → clone bare → persist
subsequent sync → fetch (incremental) → extract data
```

Benefits:
- **Network**: Only new objects transferred (deltas)
- **Disk I/O**: Append-only writes; no deletion
- **Time**: ~O(delta) instead of ~O(full)
- **Resilient**: Persistent cache survives restarts

---

## 2. Repository Cache Layer

### Storage

```
~/.bemacro/repo-cache/
  ├── {datasourceId}/
  │   ├── .git/            ← bare JGit repository (no working tree)
  │   └── .bemacro-meta/   ← metadata (last fetch timestamp, etag, etc.)
  └── ...
```

- One bare repo per datasource (not per analysis)
- Cache directory: configurable, default `~/.bemacro/repo-cache`
- No working tree checkout — saves ~40-60% disk vs full clone

### Lifecycle

| Event | Action |
|-------|--------|
| First sync for datasource | `git clone --bare <url> <cache-dir>` |
| Subsequent sync | `git fetch origin <refspecs>` |
| Datasource deleted | `rm -rf <cache-dir>` |
| Cache corrupted | Detect → delete → re-clone |
| Stale cache (>N days) | Delete → re-clone (avoid drift) |

---

## 3. Key Components

### 3.1 `BareRepoCache` (new class)

**Package:** `com.bemacro.git.infrastructure.adapter.jgit.cache`

**Responsibilities:**
- Manage bare repo lifecycle (init, fetch, cleanup)
- Provide `Repository` instance for readers
- Handle concurrent access (sync per datasource)

```java
@Component
public class BareRepoCache {

    private final Path cacheRoot;
    private final ConcurrentHashMap<UUID, Repository> openRepos;

    public BareRepoCache(@Value("${bemacro.git.cache-dir}") Path cacheRoot) { ... }

    /**
     * Returns a bare Repository, cloning or opening as needed.
     */
    public Repository getRepository(UUID datasourceId, String remoteUrl) { ... }

    /**
     * Performs incremental fetch. Returns true if new refs arrived.
     */
    public boolean fetch(UUID datasourceId) { ... }

    /**
     * Removes the cache for a datasource.
     */
    public void evict(UUID datasourceId) { ... }
}
```

### 3.2 `RepositoryCloner` (modify)

**Changes:**
- Replace `CloneCommand` with `BareRepoCache.getRepository()`
- Remove temp directory creation/deletion
- Add `fetch()` call before data extraction
- Keep failure classification (PERMANENT/TRANSIENT)

### 3.3 Cleanup Scheduler (new)

- Periodic job: iterate cache dir, remove stale entries
- Staleness threshold: configurable (default 7 days since last fetch)
- Log warnings for entries nearing staleness

---

## 4. Migration Strategy

### Phase 1: Dual Mode (config flag)

Add `bemacro.git.use-bare-cache=false` (default false).

When `false`: existing temp-clone behavior (no change).
When `true`: bare repo cache path.

### Phase 2: Gradual Rollout

1. Enable bare cache for new datasources only
2. After monitoring, enable for all datasources
3. Remove fallback code and temp-clone path

### Phase 3: Legacy Cleanup

- Remove `CloneCommand` temp dir logic
- Remove `RepositoryCloner.DeleteResilience` tests
- Clean up old temp directories on startup

---

## 5. Concurrency Model

| Scenario | Lock Scope | Strategy |
|----------|-----------|----------|
| Same datasource, concurrent sync | Per-datasource | `synchronized` on datasourceId |
| Different datasources | None | Parallel, independent |
| Cache cleanup + active sync | Per-datasource | Skip cleanup if in use |

Implementation: `ConcurrentHashMap<UUID, Semaphore>` with 1 permit.

---

## 6. Failure Handling

| Failure | Classification | Recovery |
|---------|---------------|----------|
| Clone fails (network) | `TRANSIENT` | Retry with backoff |
| Clone fails (auth) | `PERMANENT` | Delete cache, surface to user |
| Fetch fails (network) | `TRANSIENT` | Use existing cache, retry next sync |
| Cache corruption | `PERMANENT` | Delete cache, re-clone |
| Disk full | `PERMANENT` | Surface to user |

---

## 7. Configuration

```yaml
bemacro:
  git:
    cache-dir: ~/.bemacro/repo-cache   # default
    bare-repo:
      enabled: false                    # Phase 1: opt-in
      stale-days: 7                     # cleanup threshold
      fetch-timeout-seconds: 120        # per fetch
      initial-clone-timeout-seconds: 600 # first clone
```

---

## 8. Open Questions

1. **Authentication tokens**: How to handle token refresh for cached bare repos? The token used at clone time may expire by the time `fetch` is called.
   - Proposal: Store token refresh info in `.bemacro-meta/`, re-fetch token before fetch call.

2. **Multi-tenant isolation**: Same remote URL, different tokens (different users).
   - Proposal: Include `datasourceId` in cache key, not URL. Each datasource gets its own bare repo.

3. **Disk space monitoring**: Bare repos can grow unbounded.
   - Proposal: `git gc --auto` after each fetch. Configurable max size per datasource.

4. **Concurrent access from multiple pods**: If running in cluster.
   - Proposal: Phase 2 concern. For single-instance deployment, local filesystem is fine.

---

## 9. Risks

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| JGit fetch API differences across versions | Low | Medium | Pin JGit version, integration tests |
| Bare repo incompatibility with certain hosting (GitHub, GitLab, Bitbucket) | Low | High | Test with all 3 providers in staging |
| Disk space exhaustion | Medium | High | Configurable limit, monitoring, `gc --auto` |
| Token expiry between clone and fetch | Medium | Medium | Store token metadata, re-auth before fetch |
| Cache corruption due to partial write (crash during fetch) | Low | High | Atomic operations, integrity check on open |
