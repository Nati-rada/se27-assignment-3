package projects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class RegisterToProjectTest {

    private static final String PROPOSER = "dana";
    private static final String STUDENT = "111";
    private static final String PARTNER = "222";
    private static final String THIRD_STUDENT = "333";
    private static final List<String> TEAM = List.of(STUDENT, PARTNER);
    private static final String SUPERVISOR = "ד״ר כהן";

    private ProjectSystem system;
    private int approved;

    @BeforeEach
    void setUp() {
        system = new ProjectSystem(() -> LocalDate.of(2026, 11, 15));
        system.registerUser(PROPOSER, "pass");
        system.login(PROPOSER, "pass");
        for (String id : List.of(STUDENT, PARTNER, THIRD_STUDENT)) {
            system.registerStudent(id, "pass");
        }
        system.login(STUDENT, "pass");
        approved = propose("פרויקט א");
        system.approveProject(approved);
    }

    @Test
    void successfulRegistrationSavesTeamSupervisorAndStatus() {
        OperationResult result = system.registerToProject(STUDENT, approved, TEAM, SUPERVISOR);

        assertTrue(result.success());
        assertTrue(result.code() > 0);
        Project project = project(approved);
        assertEquals(TEAM, project.team());
        assertEquals(SUPERVISOR, project.supervisor());
        assertEquals("בביצוע", project.status().label());
    }

    @Test
    void registeringStudentMayAppearSecondInTheTeam() {
        assertTrue(system.registerToProject(
                STUDENT, approved, List.of(PARTNER, STUDENT), SUPERVISOR).success());
    }

    @Test
    void registrationDoesNotAffectOtherProjects() {
        int other = propose("פרויקט ב");
        system.approveProject(other);
        Project before = project(other);

        system.registerToProject(STUDENT, approved, TEAM, SUPERVISOR);

        assertEquals(before, project(other));
    }

    @Test
    void savedTeamDoesNotChangeWhenTheCallerEditsTheList() {
        List<String> team = new ArrayList<>(TEAM);
        system.registerToProject(STUDENT, approved, team, SUPERVISOR);

        team.set(1, THIRD_STUDENT);

        assertEquals(TEAM, project(approved).team());
    }

    @Test
    void sameTeamMayRegisterToAnotherProject() {
        int other = propose("פרויקט ב");
        system.approveProject(other);
        system.registerToProject(STUDENT, approved, TEAM, SUPERVISOR);

        assertTrue(system.registerToProject(STUDENT, other, TEAM, SUPERVISOR).success());
    }

    @Test
    void unregisteredStudentIsRejected() {
        assertRejected("999", approved, List.of("999", PARTNER), SUPERVISOR);
    }

    @Test
    void studentWhoDidNotLogInIsRejected() {
        assertRejected(PARTNER, approved, TEAM, SUPERVISOR);
    }

    @Test
    void loggedInUserWhoIsNotAStudentIsRejected() {
        assertRejected(PROPOSER, approved, TEAM, SUPERVISOR);
    }

    @Test
    void registeringStudentMustBeInTheTeam() {
        assertRejected(STUDENT, approved, List.of(PARTNER, THIRD_STUDENT), SUPERVISOR);
    }

    static Stream<List<String>> invalidTeams() {
        return Stream.of(
                null,
                List.of(),
                List.of(STUDENT),
                List.of(STUDENT, PARTNER, THIRD_STUDENT),
                List.of(STUDENT, STUDENT),
                List.of(STUDENT, "999"),
                List.of(STUDENT, PROPOSER),
                Arrays.asList(STUDENT, null));
    }

    @ParameterizedTest
    @MethodSource("invalidTeams")
    void invalidTeamIsRejected(List<String> team) {
        assertRejected(STUDENT, approved, team, SUPERVISOR);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void supervisorIsRequired(String supervisor) {
        assertRejected(STUDENT, approved, TEAM, supervisor);
    }

    @Test
    void existingSupervisorIsKept() {
        system.assignSupervisor(approved, SUPERVISOR);

        assertTrue(system.registerToProject(STUDENT, approved, TEAM, SUPERVISOR).success());
        assertEquals(SUPERVISOR, project(approved).supervisor());
    }

    @Test
    void spacesAroundSupervisorNameAreIgnored() {
        assertTrue(system.registerToProject(STUDENT, approved, TEAM, "  " + SUPERVISOR + " ").success());
        assertEquals(SUPERVISOR, project(approved).supervisor());

        int other = propose("פרויקט ב");
        system.approveProject(other);
        system.assignSupervisor(other, SUPERVISOR);
        assertTrue(system.registerToProject(STUDENT, other, TEAM, " " + SUPERVISOR).success());
    }

    @Test
    void requestToReplaceExistingSupervisorIsRejected() {
        system.assignSupervisor(approved, SUPERVISOR);

        assertRejected(STUDENT, approved, TEAM, "פרופ׳ לוי");
    }

    @Test
    void supervisorIsRequiredEvenWhenAlreadyAssigned() {
        system.assignSupervisor(approved, SUPERVISOR);

        assertRejected(STUDENT, approved, TEAM, " ");
    }

    @Test
    void unknownProjectIsRejected() {
        OperationResult result = system.registerToProject(STUDENT, 9999, TEAM, SUPERVISOR);

        assertFalse(result.success());
        assertFalse(result.reason().isBlank());
        assertTrue(system.findProject(9999).isEmpty());
    }

    @Test
    void projectInReviewIsRejected() {
        assertRejected(STUDENT, propose("פרויקט ב"), TEAM, SUPERVISOR);
    }

    @Test
    void rejectedProjectIsRejected() {
        int code = propose("פרויקט ב");
        system.rejectProject(code);

        assertRejected(STUDENT, code, TEAM, SUPERVISOR);
    }

    @Test
    void projectWithATeamIsRejectedAndKeepsItsTeam() {
        system.registerToProject(STUDENT, approved, TEAM, SUPERVISOR);

        assertRejected(STUDENT, approved, List.of(STUDENT, THIRD_STUDENT), SUPERVISOR);
    }

    @Test
    void registrationSucceedsAfterAFailedAttemptIsCorrected() {
        system.registerToProject(STUDENT, approved, List.of(STUDENT, "999"), "מנחה אחר");

        assertTrue(system.registerToProject(STUDENT, approved, TEAM, SUPERVISOR).success());
        assertEquals(SUPERVISOR, project(approved).supervisor());
    }

    private void assertRejected(String studentId, int code, List<String> team, String supervisor) {
        Project before = project(code);

        OperationResult result = system.registerToProject(studentId, code, team, supervisor);

        assertFalse(result.success());
        assertEquals(0, result.code());
        assertFalse(result.reason().isBlank());
        assertEquals(before, project(code));
    }

    private Project project(int code) {
        return system.findProject(code).orElseThrow();
    }

    private int propose(String name) {
        return system.addProject(PROPOSER, new ProjectProposal(
                name, "תיאור", 250, "דנה", "לוי", "dana@x.com", "050", null)).code();
    }
}
