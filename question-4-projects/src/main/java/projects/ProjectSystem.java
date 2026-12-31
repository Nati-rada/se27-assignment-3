package projects;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public class ProjectSystem {

    private static final int MIN_HOURS = 200;
    private static final int MAX_HOURS = 300;
    private static final int TEAM_SIZE = 2;

    private final Supplier<LocalDate> today;
    private final UserRegistry users = new UserRegistry();
    private final Map<Integer, Project> projects = new HashMap<>();
    private int lastProjectCode = 0;
    private int lastAccessCode = 0;

    public ProjectSystem() {
        this(LocalDate::now);
    }

    public ProjectSystem(Supplier<LocalDate> today) {
        this.today = today;
    }

    public boolean registerUser(String id, String password) {
        return users.register(id, password, false);
    }

    public boolean registerStudent(String id, String password) {
        return users.register(id, password, true);
    }

    public boolean login(String id, String password) {
        return users.login(id, password);
    }

    public void logout(String id) {
        users.logout(id);
    }

    public OperationResult addProject(String userId, ProjectProposal proposal) {
        LocalDate creationDate = today.get();
        String problem = findProposalProblem(userId, proposal, creationDate.getYear());
        if (problem != null) {
            return OperationResult.failed(problem);
        }
        int code = ++lastProjectCode;
        projects.put(code, Project.proposed(code, creationDate, proposal));
        return OperationResult.succeeded(code);
    }

    private String findProposalProblem(String userId, ProjectProposal proposal, int year) {
        if (!users.isLoggedIn(userId)) {
            return "יש להזדהות כמשתמש רשום כדי להוסיף פרויקט";
        }
        if (proposal == null) {
            return "לא נמסרו פרטי פרויקט";
        }
        if (Text.isBlank(proposal.projectName())) {
            return "חסר שם פרויקט";
        }
        if (Text.isBlank(proposal.description())) {
            return "חסר תיאור";
        }
        if (Text.isBlank(proposal.firstName())) {
            return "חסר שם פרטי";
        }
        if (Text.isBlank(proposal.lastName())) {
            return "חסר שם משפחה";
        }
        if (Text.isBlank(proposal.email())) {
            return "חסר דוא״ל";
        }
        if (Text.isBlank(proposal.phone())) {
            return "חסר טלפון";
        }
        if (proposal.estimatedHours() < MIN_HOURS || proposal.estimatedHours() > MAX_HOURS) {
            return "היקף הפרויקט חייב להיות בין " + MIN_HOURS + " ל-" + MAX_HOURS + " שעות";
        }
        if (nameExistsInYear(proposal.projectName(), year)) {
            return "כבר הוצע פרויקט בשם זה בשנת " + year;
        }
        return null;
    }

    private boolean nameExistsInYear(String name, int year) {
        return projects.values().stream()
                .filter(project -> project.creationDate().getYear() == year)
                .anyMatch(project -> project.proposal().projectName().trim().equals(name.trim()));
    }

    public OperationResult registerToProject(
            String studentId, int projectCode, List<String> teamIds, String supervisor) {
        Project project = projects.get(projectCode);
        String problem = findRegistrationProblem(studentId, project, teamIds, supervisor);
        if (problem != null) {
            return OperationResult.failed(problem);
        }
        String savedSupervisor = project.supervisor() == null ? supervisor.trim() : project.supervisor();
        projects.put(projectCode, project.startedBy(teamIds, savedSupervisor));
        return OperationResult.succeeded(++lastAccessCode);
    }

    private String findRegistrationProblem(
            String studentId, Project project, List<String> teamIds, String supervisor) {
        if (!users.isLoggedIn(studentId) || !users.isStudent(studentId)) {
            return "יש להזדהות כסטודנט רשום כדי להירשם לפרויקט";
        }
        if (project == null) {
            return "הפרויקט אינו קיים";
        }
        if (!project.team().isEmpty()) {
            return "כבר נרשם צוות לפרויקט";
        }
        if (project.status() != ProjectStatus.APPROVED) {
            return "אפשר להירשם רק לפרויקט מאושר";
        }
        if (teamIds == null || teamIds.size() != TEAM_SIZE) {
            return "צוות חייב לכלול בדיוק " + TEAM_SIZE + " סטודנטים";
        }
        if (new HashSet<>(teamIds).size() != TEAM_SIZE) {
            return "חברי הצוות חייבים להיות סטודנטים שונים";
        }
        if (!teamIds.stream().allMatch(users::isStudent)) {
            return "כל חברי הצוות חייבים להיות סטודנטים רשומים";
        }
        if (!teamIds.contains(studentId)) {
            return "הסטודנט המבצע את הרישום חייב להיכלל בצוות";
        }
        if (Text.isBlank(supervisor)) {
            return "יש לציין מנחה אקדמי";
        }
        if (project.supervisor() != null && !project.supervisor().equals(supervisor.trim())) {
            return "לפרויקט כבר שויך מנחה אחר";
        }
        return null;
    }

    public Optional<Project> findProject(int projectCode) {
        return Optional.ofNullable(projects.get(projectCode));
    }

    public void approveProject(int projectCode) {
        decide(projectCode, ProjectStatus.APPROVED);
    }

    public void rejectProject(int projectCode) {
        decide(projectCode, ProjectStatus.REJECTED);
    }

    private void decide(int projectCode, ProjectStatus decision) {
        Project project = existingProject(projectCode);
        if (project.status() != ProjectStatus.IN_REVIEW) {
            throw new IllegalStateException("Project " + projectCode + " is not in review");
        }
        projects.put(projectCode, project.withStatus(decision));
    }

    public void assignSupervisor(int projectCode, String supervisor) {
        Project project = existingProject(projectCode);
        if (Text.isBlank(supervisor)) {
            throw new IllegalArgumentException("Supervisor name is required");
        }
        if (project.supervisor() != null) {
            throw new IllegalStateException("Project " + projectCode + " already has a supervisor");
        }
        projects.put(projectCode, project.withSupervisor(supervisor.trim()));
    }

    private Project existingProject(int projectCode) {
        Project project = projects.get(projectCode);
        if (project == null) {
            throw new IllegalArgumentException("No project with code " + projectCode);
        }
        return project;
    }
}
