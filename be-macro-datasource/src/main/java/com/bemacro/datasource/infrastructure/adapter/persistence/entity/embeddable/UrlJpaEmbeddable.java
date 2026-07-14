package com.bemacro.datasource.infrastructure.adapter.persistence.entity.embeddable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UrlJpaEmbeddable {

    @Column(name = "url", length = 2048)
    private String value;

    private UrlJpaEmbeddable(String value) {
        this.value = value;
    }

    public static UrlJpaEmbeddable of(String url) {
        return new UrlJpaEmbeddable(url);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof UrlJpaEmbeddable that))
            return false;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
