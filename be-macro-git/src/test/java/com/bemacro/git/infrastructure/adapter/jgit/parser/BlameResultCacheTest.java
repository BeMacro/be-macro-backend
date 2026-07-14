package com.bemacro.git.infrastructure.adapter.jgit.parser;

import org.eclipse.jgit.blame.BlameResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class BlameResultCacheTest {

    @Nested
    @DisplayName("get")
    class Get {

        @Test
        void unknownKey_shouldReturnNull() {
            BlameResultCache cache = new BlameResultCache(100);

            BlameResult result = cache.get("sha1", "path/to/file.java");

            assertThat(result).isNull();
        }

        @Test
        void storedValue_shouldReturnIt() {
            BlameResultCache cache = new BlameResultCache(100);
            BlameResult expected = mock(BlameResult.class);
            cache.put("sha1", "path/to/file.java", expected);

            BlameResult result = cache.get("sha1", "path/to/file.java");

            assertThat(result).isSameAs(expected);
        }
    }

    @Nested
    @DisplayName("put")
    class Put {

        @Test
        void nullResult_shouldNotStore() {
            BlameResultCache cache = new BlameResultCache(100);

            cache.put("sha1", "file.java", null);
            BlameResult result = cache.get("sha1", "file.java");

            assertThat(result).isNull();
            assertThat(cache.size()).isZero();
        }

        @Test
        void whenFull_shouldSkipNewEntries() {
            BlameResultCache cache = new BlameResultCache(2);
            cache.put("sha1", "a.java", mock(BlameResult.class));
            cache.put("sha2", "b.java", mock(BlameResult.class));

            cache.put("sha3", "c.java", mock(BlameResult.class));

            assertThat(cache.size()).isEqualTo(2);
            assertThat(cache.get("sha3", "c.java")).isNull();
        }

        @Test
        void sameKey_shouldNotDoubleCount() {
            BlameResultCache cache = new BlameResultCache(100);
            cache.put("sha1", "file.java", mock(BlameResult.class));

            cache.put("sha1", "file.java", mock(BlameResult.class));

            assertThat(cache.size()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Statistics")
    class Statistics {

        @Test
        void getHitsAndMisses_shouldTrackCorrectly() {
            BlameResultCache cache = new BlameResultCache(100);
            cache.put("sha1", "a.java", mock(BlameResult.class));

            cache.get("sha1", "a.java");
            cache.get("sha1", "a.java");
            cache.get("unknown", "x.java");

            assertThat(cache.getHits()).isEqualTo(2);
            assertThat(cache.getMisses()).isEqualTo(1);
        }

        @Test
        void size_shouldReportCorrectCount() {
            BlameResultCache cache = new BlameResultCache(100);
            assertThat(cache.size()).isZero();

            cache.put("sha1", "a.java", mock(BlameResult.class));
            assertThat(cache.size()).isEqualTo(1);

            cache.put("sha2", "b.java", mock(BlameResult.class));
            assertThat(cache.size()).isEqualTo(2);
        }
    }
}
