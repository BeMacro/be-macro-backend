# Agile Space Metric Collector: Architectural Design & Philosophy

## 1. Executive Summary & Philosophy

The **Agile Space Metric Collector** is an **Intelligence Layer** built on top of external work tracking systems (Jira, Azure DevOps).

### The "Why"
Most metric tools fail because they:
1.  **Trust the Source Blindly**: They assume the source data is clean. It rarely is.
2.  **Focus on "Now"**: They lose historical context.
3.  **Lack "Human" Context**: We see "Ping-Ponging" (indecision) and "Zombies" (abandonment).

### The "How" - Core Principles
1.  **Raw Data Preservation (The Black Box)**: We never discard the original payload. Every fetch stores the *exact* JSON/response.
    *   **Re-Analysis Capability**: If we change the Mapping logic (e.g., move "QA" from Cycle Time to Review), we allow the user to **Re-Calculate** metrics from the *stored raw data* without re-fetching from Jira/Azure.
2.  **Universal Normalization**: A Jira Bug and an Azure Defect are consistent entities.
3.  **Metric as a Config**: Metrics are configurable logic blocks.

---

## 2. Technical Strategy: The Integration Layer

### Decision: Custom REST Client (No SDKs)
**Verdict**: We will build a lightweight **Custom REST Client**, avoiding heavy vendor SDKs.
*   **Rationale**: 
    1.  **Raw Data Control**: We need the pure JSON blob. SDKs force-parse this, losing data.
    2.  **Agility**: We only need Search/Detail APIs.

---

## 3. The Analysis Configuration Flow (The 'Wizard')

The setup process is a "Wizard" style flow designed for simplicity but deep granularity.

### Step 1: Data Source & Context
*   **Source**: Select Provider (Jira/Azure).
*   **Board Selection**: User selects a specific Board. **One Analysis = One Board** (no multi-board support per analysis).
*   **Methodology**: `Scrum` (Sprint-based) or `Kanban` (Flow-based).
    *   *Scrum*: Data is fetched and analyzed within the Sprint's **start and end dates**.
    *   *Kanban*: Data is analyzed based purely on **Work Item state transitions** (no date boundaries).

### Step 2: Granular Phase Mapping (The Standardizer)
The user must map their columns to specific **Time Phases**. Unlike rigid tools, we allow the user to define *how* they break down their time, while offering smart industry-standard defaults.

#### A. Reaction Time Configuration (Pre-Work)
This measures the time from "Creation" to "Start of Real Work".
*   **User Configurable Phases**: The user can define multiple phases here.
    *   *Default Recommendation*:
        1.  **Pickup**: Work waiting to be assigned (e.g., "To Do", "Ready for Dev").
        2.  **Action/Refinement**: Work assigned but not yet being coded (e.g., "Analysis", "Design").
*   **Metric**: Total Reaction Time = Sum of all phases defined in this bucket.

#### B. Cycle Time Configuration (Value Creation)
This measures the time from "Start of Real Work" to "Value Delivered".
*   **User Configurable Phases**: The user defines the breakdown of their development process.
    *   *Default Recommendation* (The "Standard 3"):
        1.  **Coding**: Active development (e.g., "In Progress").
        2.  **Review**: Peer review steps (e.g., "PR Open", "Code Review").
        3.  **Test/QA**: Verification steps (e.g., "QA", "In Test").
    *   *Custom Example*: A user might just want 2 phases: "Building" and "Verifying".
*   **Metric**: Total Cycle Time = Sum of all phases defined in this bucket.
*   **Lead Time** = Total Reaction Time + Total Cycle Time.

> [!IMPORTANT]
> **Phase Ordering & Dependency**: Phases are **ordered** and **sequential**. The order in which the user defines phases matters:
> 1.  Phases are numbered implicitly (Phase 1 → Phase 2 → Phase 3 → Done).
> 2.  A transition from a **later phase** back to an **earlier phase** (e.g., Review → Coding) is detected as a **Regression** (Ping-Pong).
> 3.  This ordering enables metrics like: "Items regressed from QA to Coding X times."

#### C. Done State Definition (Completion Marker)
The user must define which Status(es) or Column(s) represent **"Done"**. This is NOT a phase with duration; it is the **end marker** that stops the Cycle Time clock.
*   *Examples*: "Done", "Closed", "Released".

### Step 3: Defect & Severity Mapping (The Quality Gate)
To measure "Defect Density" and "Bug Churn", we must identify what a "Bug" is and how bad it is.

#### A. Defect Identification
*   **User Action**: Selects Issue Types that represent Defects.
    *   *Defaults*: "Bug", "Defect", "Hotfix".
    *   *Custom*: A user might use "Prod Issue" as a type.

#### B. Severity Configuration (Priority Normalization)
Standardizing "Importance" across different teams is hard.
1.  **Field Selection**: The user selects *which* field on the Work Item represents "Severity/Priority".
    *   *Option 1*: Standard "Priority" field (Jira Default).
    *   *Option 2*: Custom Field (e.g., "Customer Impact", "Severity Level").
2.  **Value Mapping**: The user maps the *values* of that field to our **Internal Severity Scale**:
    *   **CRITICAL**: System Down, P1, Blocker.
    *   **HIGH**: Major feature broken, P2, Critical.
    *   **MEDIUM**: Minor bug, P3, Major.
    *   **LOW**: Cosmetic, P4, Minor.
*   *Defaults*: We provide a "Global Settings" template that pre-maps standard Jira priorities (Highest->Critical), but the user can override this local Analysis.

### Step 4: Anomaly & Policy Configuration
Configs to filter noise and detect bad patterns.
*   **Grace Period (Scope Buffer)**:
    *   *Scrum*: "Ignore changes/additions within **X** hours of Sprint Start." (e.g., 24h allows for day 1 planning adjustments).
    *   *Kanban*: "Ignore changes within **Y** minutes of creation." (Fixing typos/mistakes).
*   **Zombie Threshold**: "Inactive for > **X** days in [Select Phases]."
*   **Ping-Pong Threshold**: "Re-enters 'Coding' from 'Review/Test' > **Y** times."

---

## 4. Data Consistency & Updates

### The "Upsert" Problem
**Scenario**: We fetched a ticket on the 7th. It changed on the 18th (e.g., moved to Done).
*   **Solution**: The Collector uses `external_id` as the unique key.
    1.  **Fetch**: We always fetch based on `updatedDate > lastSyncDate`.
    2.  **Detect**: If `external_id` exists in `raw_data`, we **Update** the `payload` and `fetch_timestamp`.
    3.  **Trigger**: An update to `raw_data` automatically triggers the **Analysis Engine** for that specific item to re-calculate its normalized metrics (Lead Time, Status, etc.).
    *   This ensures that historical items (even closed sprints) reflect their *current* reality if changed retrospectively.

---

## 5. Domain Model & Persistence Strategy

### A. The Source of Truth: `RawWorkItem`
This is the **ONLY** data we fetch from outside.
*   **Persisted**: YES.
*   **Content**: `external_id`, `source_id`, `json_payload`, `fetch_time`.
*   **Role**: The immutable history. If we delete this, we lose the connection to reality.

### B. The Analysis Cache: `WorkItemAnalysisResult` (formerly `NormalizedWorkItem`)
You asked: *"Is NormalizedWorkItem an entity?"*
*   **Answer**: It is a **Derived Entity** (a glorified cache). We **Calculate** it from `RawWorkItem` using the `AgileAnalysis` config.
*   **Why Persist It?**: For Dashboard performance. We cannot parse JSON blobs for 10,000 tickets every time a user opens the chart.
*   **Lifecycle**:
    *   It is **Deleted & Re-created** whenever the Mapping Configuration changes.
    *   It is **Updated** whenever `RawWorkItem` is updated.
*   **Content**: `is_zombie`, `ping_pong_count`, `cycle_time_breakdown`, `severity`.

### `AgileAnalysis` (Config Root)
*   `id`: UUID
*   `reaction_time_config`: List<PhaseConfig> (e.g., `[{name: "Pickup", columns: [...]}, {name: "Action", columns: [...]}]`)
*   `cycle_time_config`: List<PhaseConfig> (e.g., `[{name: "Coding", columns: [...]}, {name: "Review", columns: [...]}, {name: "Test", columns: [...]}]`)
*   `mapping_defect`: JSON (`bug_types`, `severity_field_id`, `severity_value_map`)
*   `policies`: JSON (`grace_period_hours`, `zombie_days`)
*   `done_statuses`: List<String> (e.g., `["Done", "Closed"]`)

---

## 6. Scope & Deferred Decisions

| Topic | Decision |
|---|---|
| **Multi-Board Analysis** | Not supported. 1 Analysis = 1 Board. |
| **Timezone Handling** | Deferred. All dates stored/processed as-is from source. |
| **Edge Cases (Skip States)** | Handled by the Metric Calculation Engine, not the Collector. If an item skips a phase, that phase's duration is simply `0`. |
