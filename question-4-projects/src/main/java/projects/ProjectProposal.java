package projects;

public record ProjectProposal(
        String projectName,
        String description,
        int estimatedHours,
        String firstName,
        String lastName,
        String email,
        String phone,
        String organization) {
}
