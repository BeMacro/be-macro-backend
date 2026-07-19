package com.bemacro.organization.application.service;

import com.bemacro.organization.application.port.output.TeamMetricProviderRepository;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.domain.exception.DuplicateMetricSourceException;
import com.bemacro.organization.domain.exception.TeamMetricProviderNotFoundException;
import com.bemacro.organization.domain.exception.TeamMetricSourceNotFoundException;
import com.bemacro.organization.domain.exception.TeamNotFoundException;
import com.bemacro.organization.presentation.dto.AddMetricSourceRequest;
import com.bemacro.organization.presentation.dto.CreateTeamMetricProviderRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TeamMetricProviderService {

    private final TeamMetricProviderRepository providerRepository;
    private final TeamRepository teamRepository;

    public TeamMetricProvider create(UUID teamId, CreateTeamMetricProviderRequest request) {
        Team team = teamRepository.findById(teamId)
            .orElseThrow(() -> new TeamNotFoundException(teamId));

        TeamMetricProvider provider = new TeamMetricProvider();
        provider.setTeam(team);
        provider.setName(request.name());
        provider.setEnabled(request.enabled() != null ? request.enabled() : true);

        TeamMetricProvider savedProvider = providerRepository.save(provider);

        if (CollectionUtils.isNotEmpty(request.sources())) {
            for (CreateTeamMetricProviderRequest.SourceRequest sourceRequest : request.sources()) {
                TeamMetricSource source = new TeamMetricSource();
                source.setProvider(savedProvider);
                source.setAnalysisId(sourceRequest.analysisId());
                source.setAnalysisType(sourceRequest.analysisType());
                source.setEnabled(sourceRequest.enabled() != null ? sourceRequest.enabled() : true);
                providerRepository.saveSource(source);
            }
        }

        return savedProvider;
    }

    @Transactional(readOnly = true)
    public TeamMetricProvider findById(UUID id) {
        return providerRepository.findById(id)
            .orElseThrow(() -> new TeamMetricProviderNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<TeamMetricProvider> findByTeamId(UUID teamId) {
        return providerRepository.findByTeamId(teamId);
    }

    @Transactional(readOnly = true)
    public List<TeamMetricProvider> findEnabledByTeamId(UUID teamId) {
        return providerRepository.findByTeamIdAndEnabledTrue(teamId);
    }

    public TeamMetricProvider update(UUID id, String name, Boolean enabled) {
        TeamMetricProvider provider = findById(id);
        
        if (name != null) provider.setName(name);
        if (enabled != null) provider.setEnabled(enabled);
        
        return providerRepository.save(provider);
    }

    public void delete(UUID id) {
        findById(id);
        providerRepository.deleteById(id);
    }

    public TeamMetricSource addSource(UUID providerId, AddMetricSourceRequest request) {
        TeamMetricProvider provider = findById(providerId);

        if (providerRepository.existsSource(providerId, request.analysisId())) {
            throw new DuplicateMetricSourceException(providerId, request.analysisId());
        }

        TeamMetricSource source = new TeamMetricSource();
        source.setProvider(provider);
        source.setAnalysisId(request.analysisId());
        source.setAnalysisType(request.analysisType());
        source.setEnabled(request.enabled() != null ? request.enabled() : true);

        return providerRepository.saveSource(source);
    }

    public void removeSource(UUID providerId, UUID sourceId) {
        findById(providerId);
        
        TeamMetricSource source = providerRepository.findSourceById(sourceId)
            .orElseThrow(() -> new TeamMetricSourceNotFoundException(sourceId));
        
        if (!source.getProvider().getId().equals(providerId)) {
            throw new TeamMetricSourceNotFoundException(sourceId);
        }
        
        providerRepository.deleteSourceById(providerId, sourceId);
    }

    @Transactional(readOnly = true)
    public List<TeamMetricSource> findSourcesByProviderId(UUID providerId) {
        return providerRepository.findSourcesByProviderId(providerId);
    }
}
