#!/usr/bin/env bash
# API smoke test – development-analyses, commits, pull-requests, metrics.
# Usage: ./scripts/api-test.sh [BASE_URL]
# Default BASE_URL: http://localhost:8080

set -e
BASE_URL="${1:-http://localhost:8080}"

echo "=============================================="
echo "  Be-Macro API Smoke Test"
echo "  Base URL: $BASE_URL"
echo "=============================================="

# 1. List analyses
echo ""
echo "[1] GET /api/v1/development-analyses"
STATUS=$(curl -s -o /tmp/be-macro-analyses.json -w "%{http_code}" "$BASE_URL/api/v1/development-analyses")
echo "     HTTP $STATUS"
if [ "$STATUS" != "200" ]; then
  echo "     FAIL: expected 200"
  exit 1
fi
COUNT=$(grep -o '"id":' /tmp/be-macro-analyses.json | wc -l | tr -d ' ')
echo "     OK – $COUNT analysis(es)"

# 2. Get first analysis id and test commits / PRs / metrics
ANALYSIS_ID=$(python3 -c "
import json
with open('/tmp/be-macro-analyses.json') as f:
    data = json.load(f)
print(data[0]['id'] if data else '')
" 2>/dev/null || echo "")

if [ -n "$ANALYSIS_ID" ]; then
  echo ""
  echo "[2] GET /api/v1/development-analyses/$ANALYSIS_ID"
  STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/v1/development-analyses/$ANALYSIS_ID")
  echo "     HTTP $STATUS"
  [ "$STATUS" != "200" ] && echo "     FAIL" && exit 1
  echo "     OK"

  echo ""
  echo "[3] GET /api/v1/development-analyses/$ANALYSIS_ID/commits (CommitFilterCriteria + spec)"
  STATUS=$(curl -s -o /tmp/be-macro-commits.json -w "%{http_code}" "$BASE_URL/api/v1/development-analyses/$ANALYSIS_ID/commits")
  echo "     HTTP $STATUS"
  [ "$STATUS" != "200" ] && echo "     FAIL" && exit 1
  COMMIT_COUNT=$(grep -o '"sha":' /tmp/be-macro-commits.json 2>/dev/null | wc -l | tr -d ' ')
  echo "     OK – $COMMIT_COUNT commit(s)"

  echo ""
  echo "[4] GET /api/v1/development-analyses/$ANALYSIS_ID/pull-requests (PullRequestFilterCriteria + spec)"
  STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/v1/development-analyses/$ANALYSIS_ID/pull-requests")
  echo "     HTTP $STATUS"
  [ "$STATUS" != "200" ] && echo "     FAIL" && exit 1
  echo "     OK"

  echo ""
  echo "[5] GET /api/v1/development-analyses/$ANALYSIS_ID/metrics/bottlenecks"
  STATUS=$(curl -s -o /tmp/be-macro-bottlenecks.json -w "%{http_code}" "$BASE_URL/api/v1/development-analyses/$ANALYSIS_ID/metrics/bottlenecks?startDate=2025-01-01&endDate=2025-12-31")
  echo "     HTTP $STATUS"
  [ "$STATUS" != "200" ] && echo "     FAIL" && exit 1
  # When no bottlenecks, response should be 200 with empty list (not error)
  echo "     OK (bottlenecks when none: empty list expected)"

  echo ""
  echo "[6] GET /api/v1/development-analyses/$ANALYSIS_ID/metrics/overview (if exists)"
  STATUS=$(curl -s -o /tmp/be-macro-overview.json -w "%{http_code}" "$BASE_URL/api/v1/development-analyses/$ANALYSIS_ID/metrics/overview")
  echo "     HTTP $STATUS (200 or 404 depending on implementation)"
else
  echo ""
  echo "[2–6] Skipped (no analysis id)"
fi

echo ""
echo "[7] GET /actuator/health"
STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/actuator/health")
echo "     HTTP $STATUS"
[ "$STATUS" != "200" ] && echo "     FAIL" && exit 1
echo "     OK"

echo ""
echo "=============================================="
echo "  All API smoke tests passed."
echo "  Full E2E scenarios: see docs/E2E_DEVELOPMENT_ANALYSIS.md"
echo "  Refactor 0 investigation: be-macro-git/docs/REFACTOR_WORK_TYPE_INVESTIGATION.md"
echo "=============================================="
