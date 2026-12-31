package projects;

public record OperationResult(boolean success, int code, String reason) {

    static OperationResult succeeded(int code) {
        return new OperationResult(true, code, "");
    }

    static OperationResult failed(String reason) {
        return new OperationResult(false, 0, reason);
    }
}
