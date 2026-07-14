package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.application.port.output.GitFailureClassifierPort;
import com.bemacro.git.domain.valueobject.constants.FailureClassification;
import org.springframework.stereotype.Component;

@Component
public class GitFailureClassifierAdapter implements GitFailureClassifierPort {

    @Override
    public FailureClassification classify(Throwable throwable) {
        return GitFailureClassifier.classify(throwable);
    }
}