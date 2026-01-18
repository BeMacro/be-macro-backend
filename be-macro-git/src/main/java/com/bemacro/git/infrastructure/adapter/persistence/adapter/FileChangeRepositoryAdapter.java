package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.port.output.FileChangeRepository;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.CommitDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.FileChangeJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Adapter implementing FileChangeRepository port using JPA.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileChangeRepositoryAdapter implements FileChangeRepository {

    private final FileChangeJpaRepository fileChangeJpaRepository;
    private final CommitDataAccessMapper mapper;

    @Override
    @Transactional
    public FileChange save(FileChange fileChange) {
        var entity = mapper.toJpaEntity(fileChange);
        fileChangeJpaRepository.save(entity);
        fileChange.setId(entity.getId());
        return fileChange;
    }

    @Override
    @Transactional
    public List<FileChange> saveAll(List<FileChange> fileChanges) {
        var entities = fileChanges.stream()
                .map(mapper::toJpaEntity)
                .collect(Collectors.toList());
        fileChangeJpaRepository.saveAll(entities);
        return fileChanges;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FileChange> findById(UUID id) {
        return fileChangeJpaRepository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileChange> findByCommitSha(String commitSha) {
        return fileChangeJpaRepository.findByCommitSha(commitSha).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteByCommitSha(String commitSha) {
        fileChangeJpaRepository.deleteByCommitSha(commitSha);
    }
}
