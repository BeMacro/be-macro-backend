package com.bemacro.query.core;

/**
 * Example usage of QueryLibrary.
 * This class demonstrates how to use the QueryBuilder API.
 */
public class QueryExamples {

    /**
     * Example: Simple query with equals
     * <pre>
     * Query&lt;Commit&gt; query = QueryBuilder.&lt;Commit&gt;create()
     *     .where("author.email").equals("john@example.com")
     *     .build();
     * </pre>
     */

    /**
     * Example: Query with multiple conditions (AND)
     * <pre>
     * Query&lt;Commit&gt; query = QueryBuilder.&lt;Commit&gt;create()
     *     .where("author.email").eq("john@example.com")
     *     .and("committerDate").between(startDate, endDate)
     *     .and("isMergeCommit").eq(false)
     *     .build();
     * </pre>
     */

    /**
     * Example: Query with OR condition
     * <pre>
     * Query&lt;PullRequest&gt; query = QueryBuilder.&lt;PullRequest&gt;create()
     *     .where("state").in(OPEN, MERGED)
     *     .or("author.login").contains("john")
     *     .build();
     * </pre>
     */

    /**
     * Example: Query with nested conditions
     * <pre>
     * Query&lt;PullRequest&gt; query = QueryBuilder.&lt;PullRequest&gt;create()
     *     .where("state").eq(OPEN)
     *     .and(QueryBuilder.&lt;PullRequest&gt;create()
     *         .where("mergedAt").isNotNull()
     *         .and("mergedBy").eq("admin")
     *         .build())
     *     .build();
     * </pre>
     */

    /**
     * Example: Query with date range
     * <pre>
     * Query&lt;Commit&gt; query = QueryBuilder.&lt;Commit&gt;create()
     *     .where("committerDate").between(startDate, endDate)
     *     .and("author.email").eq("john@example.com")
     *     .build();
     * </pre>
     */

    /**
     * Example: Query with string operations
     * <pre>
     * Query&lt;PullRequest&gt; query = QueryBuilder.&lt;PullRequest&gt;create()
     *     .where("title").contains("bug")
     *     .and("author.login").startsWith("john")
     *     .build();
     * </pre>
     */

    /**
     * Example: Convert to JPA Specification
     * <pre>
     * Query&lt;Commit&gt; query = QueryBuilder.&lt;Commit&gt;create()
     *     .where("author.email").eq("john@example.com")
     *     .build();
 *
     * Specification&lt;Commit&gt; spec = query.toSpecification();
     * Page&lt;Commit&gt; results = repository.findAll(spec, pageable);
     * </pre>
     */
}
