package projects;

import java.time.LocalDate;
import java.util.List;

public record Project(
        int code,
        LocalDate creationDate,
        ProjectProposal proposal,
        ProjectStatus status,
        String supervisor,
        List<String> team) {

    public Project {
        team = List.copyOf(team);
    }

    static Project proposed(int code, LocalDate creationDate, ProjectProposal proposal) {
        return new Project(code, creationDate, proposal, ProjectStatus.IN_REVIEW, null, List.of());
    }

    Project withStatus(ProjectStatus newStatus) {
        return new Project(code, creationDate, proposal, newStatus, supervisor, team);
    }

    Project withSupervisor(String newSupervisor) {
        return new Project(code, creationDate, proposal, status, newSupervisor, team);
    }

    Project startedBy(List<String> newTeam, String newSupervisor) {
        return new Project(code, creationDate, proposal, ProjectStatus.IN_PROGRESS, newSupervisor, newTeam);
    }
}
