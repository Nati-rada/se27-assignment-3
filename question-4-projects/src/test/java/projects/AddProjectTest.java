package projects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class AddProjectTest {

    private static final String USER = "dana";

    private LocalDate today = LocalDate.of(2026, 11, 15);
    private ProjectSystem system;

    @BeforeEach
    void setUp() {
        system = new ProjectSystem(() -> today);
        system.registerUser(USER, "pass");
        system.login(USER, "pass");
    }

    @Test
    void validProposalIsSavedWithAllDetails() {
        ProjectProposal proposal = valid();

        OperationResult result = system.addProject(USER, proposal);

        assertTrue(result.success());
        assertTrue(result.code() > 0);
        Project saved = system.findProject(result.code()).orElseThrow();
        assertEquals(result.code(), saved.code());
        assertEquals(proposal, saved.proposal());
        assertEquals(LocalDate.of(2026, 11, 15), saved.creationDate());
        assertEquals("בבדיקה", saved.status().label());
        assertNull(saved.supervisor());
        assertEquals(List.of(), saved.team());
    }

    @Test
    void everyProjectGetsItsOwnCode() {
        int first = system.addProject(USER, named("A")).code();
        int second = system.addProject(USER, named("B")).code();

        assertNotEquals(first, second);
        assertEquals("A", system.findProject(first).orElseThrow().proposal().projectName());
        assertEquals("B", system.findProject(second).orElseThrow().proposal().projectName());
    }

    @Test
    void defaultConstructorUsesTheComputerDate() {
        ProjectSystem realClock = new ProjectSystem();
        realClock.registerUser(USER, "pass");
        realClock.login(USER, "pass");

        LocalDate before = LocalDate.now();
        int code = realClock.addProject(USER, valid()).code();
        LocalDate after = LocalDate.now();

        LocalDate created = realClock.findProject(code).orElseThrow().creationDate();
        assertFalse(created.isBefore(before) || created.isAfter(after));
    }

    @Test
    void unregisteredUserCannotAddProject() {
        assertRejected(system.addProject("stranger", valid()));
    }

    @Test
    void registeredUserWhoDidNotLogInCannotAddProject() {
        system.registerUser("noa", "pass");

        assertRejected(system.addProject("noa", valid()));
    }

    @Test
    void wrongPasswordDoesNotIdentifyTheUser() {
        system.registerUser("noa", "pass");

        assertFalse(system.login("noa", "wrong"));
        assertRejected(system.addProject("noa", valid()));
    }

    @Test
    void userCannotAddProjectAfterLogout() {
        system.logout(USER);

        assertRejected(system.addProject(USER, valid()));
    }

    @Test
    void takenIdCannotBeRegisteredAgain() {
        assertFalse(system.registerUser(USER, "other"));
        assertFalse(system.login(USER, "other"));
    }

    static Stream<Arguments> proposalsWithOneMissingField() {
        return Stream.of(null, "", "   ").flatMap(missing -> Stream.of(
                Arguments.of("projectName", new ProjectProposal(missing, "d", 250, "f", "l", "e", "p", "o")),
                Arguments.of("description", new ProjectProposal("n", missing, 250, "f", "l", "e", "p", "o")),
                Arguments.of("firstName", new ProjectProposal("n", "d", 250, missing, "l", "e", "p", "o")),
                Arguments.of("lastName", new ProjectProposal("n", "d", 250, "f", missing, "e", "p", "o")),
                Arguments.of("email", new ProjectProposal("n", "d", 250, "f", "l", missing, "p", "o")),
                Arguments.of("phone", new ProjectProposal("n", "d", 250, "f", "l", "e", missing, "o"))));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("proposalsWithOneMissingField")
    void missingRequiredFieldIsRejected(String field, ProjectProposal proposal) {
        assertRejected(system.addProject(USER, proposal));
    }

    @Test
    void missingProposalIsRejected() {
        assertRejected(system.addProject(USER, null));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void organizationIsOptional(String organization) {
        ProjectProposal proposal = new ProjectProposal("n", "d", 250, "f", "l", "e", "p", organization);

        assertTrue(system.addProject(USER, proposal).success());
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 250, 300})
    void hoursInsideRangeAreAccepted(int hours) {
        assertTrue(system.addProject(USER, withHours(hours)).success());
    }

    @ParameterizedTest
    @ValueSource(ints = {-250, 0, 199, 301})
    void hoursOutsideRangeAreRejected(int hours) {
        assertRejected(system.addProject(USER, withHours(hours)));
    }

    @Test
    void sameNameInSameYearIsRejectedEvenForAnotherProposerAndOrganization() {
        system.addProject(USER, valid());
        system.registerUser("noa", "pass");
        system.login("noa", "pass");
        ProjectProposal sameName = new ProjectProposal(
                valid().projectName(), "אחר", 200, "נועה", "כהן", "noa@x.com", "052", "ארגון אחר");

        OperationResult result = system.addProject("noa", sameName);

        assertFalse(result.success());
        assertFalse(result.reason().isBlank());
    }

    @Test
    void surroundingSpacesAreIgnoredWhenComparingNames() {
        system.addProject(USER, named("  Robot "));

        assertFalse(system.addProject(USER, named("Robot")).success());
        assertFalse(system.addProject(USER, named(" Robot   ")).success());
    }

    @Test
    void innerSpacesAreSignificant() {
        system.addProject(USER, named("My Robot"));

        assertTrue(system.addProject(USER, named("MyRobot")).success());
    }

    @Test
    void nameComparisonIsCaseSensitive() {
        system.addProject(USER, named("Robot"));

        assertTrue(system.addProject(USER, named("robot")).success());
    }

    @Test
    void sameNameIsAllowedOnceTheCalendarYearChanges() {
        today = LocalDate.of(2026, 12, 31);
        assertTrue(system.addProject(USER, valid()).success());

        today = LocalDate.of(2027, 1, 1);
        assertTrue(system.addProject(USER, valid()).success());
    }

    @Test
    void firstAndLastDayOfTheSameYearShareTheNameRule() {
        today = LocalDate.of(2026, 1, 1);
        system.addProject(USER, valid());

        today = LocalDate.of(2026, 12, 31);
        assertFalse(system.addProject(USER, valid()).success());
    }

    @Test
    void failedProposalDoesNotReserveItsName() {
        assertFalse(system.addProject(USER, withHours(199)).success());

        assertTrue(system.addProject(USER, withHours(200)).success());
    }

    @Test
    void failedDuplicateDoesNotChangeTheOriginalProject() {
        int code = system.addProject(USER, valid()).code();
        Project original = system.findProject(code).orElseThrow();

        system.addProject(USER, withHours(300));

        assertEquals(original, system.findProject(code).orElseThrow());
    }

    private void assertRejected(OperationResult result) {
        assertFalse(result.success());
        assertEquals(0, result.code());
        assertFalse(result.reason().isBlank());
        assertTrue(system.findProject(1).isEmpty());
    }

    private static ProjectProposal valid() {
        return named("מערכת השאלות");
    }

    private static ProjectProposal named(String name) {
        return new ProjectProposal(name, "תיאור קצר", 250, "דנה", "לוי", "dana@x.com", "050", "עמותה");
    }

    private static ProjectProposal withHours(int hours) {
        return new ProjectProposal(
                "מערכת השאלות", "תיאור קצר", hours, "דנה", "לוי", "dana@x.com", "050", "עמותה");
    }
}
