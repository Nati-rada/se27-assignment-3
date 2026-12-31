package projects;

final class Text {

    private Text() {
    }

    static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
