package com.bemacro.organization.application.service;

import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.exception.TeamNotFoundException;
import com.bemacro.organization.domain.enums.UserStatus;
import com.bemacro.organization.presentation.dto.CreateTeamRequest;
import com.bemacro.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TeamServiceCycleTest {

    @Mock private TeamRepository teamRepository;

    private TeamService teamService;

    private final UUID orgId = UUID.randomUUID();
    private final UUID levelId = UUID.randomUUID();
    private final UUID parentTeamId = UUID.randomUUID();
    private final UUID childTeamId = UUID.randomUUID();

    private Team parentTeam;
    private Team childTeam;

    @BeforeEach
    void setUp() {
        teamService = new TeamService(teamRepository);

        parentTeam = new Team();
        parentTeam.setId(parentTeamId);
        parentTeam.setDepthLevel(0);

        childTeam = new Team();
        childTeam.setId(childTeamId);
        childTeam.setParentTeam(parentTeam);
        childTeam.setDepthLevel(1);

        lenient().when(teamRepository.findById(parentTeamId)).thenReturn(Optional.of(parentTeam));
        lenient().when(teamRepository.findById(childTeamId)).thenReturn(Optional.of(childTeam));
    }

    @Nested
    @DisplayName("Cycle detection on parent update")
    class CycleDetection {

        @Test
        @DisplayName("Setting child as parent of its own ancestor should be rejected")
        void childAsParent_shouldReject() {
            when(teamRepository.findById(childTeamId)).thenReturn(Optional.of(childTeam));
            when(teamRepository.findAncestorTeamIds(childTeamId)).thenReturn(Set.of(parentTeamId));

            assertThatThrownBy(() -> teamService.updateParent(parentTeamId, childTeamId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("cycleDetected");
        }

        @Test
        @DisplayName("Setting self as parent should be rejected")
        void selfAsParent_shouldReject() {
            assertThatThrownBy(() -> teamService.updateParent(parentTeamId, parentTeamId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("cycleDetected");
        }

        @Test
        @DisplayName("Valid parent change should succeed")
        void validParentChange_shouldSucceed() {
            UUID newParentId = UUID.randomUUID();
            Team newParent = new Team();
            newParent.setId(newParentId);
            newParent.setDepthLevel(2);

            when(teamRepository.findById(parentTeamId)).thenReturn(Optional.of(parentTeam));
            when(teamRepository.findById(newParentId)).thenReturn(Optional.of(newParent));
            when(teamRepository.findAncestorTeamIds(newParentId)).thenReturn(Set.of());
            when(teamRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            lenient().when(teamRepository.findAncestorTeamIds(parentTeamId)).thenReturn(Set.of());

            Team result = teamService.updateParent(parentTeamId, newParentId);

            assertThat(result.getParentTeam().getId()).isEqualTo(newParentId);
            assertThat(result.getDepthLevel()).isEqualTo(3);
        }
    }
}
