package projects;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

class UserRegistry {

    private record User(String password, boolean isStudent) {
    }

    private final Map<String, User> users = new HashMap<>();
    private final Set<String> loggedIn = new HashSet<>();

    boolean register(String id, String password, boolean isStudent) {
        if (Text.isBlank(id) || Text.isBlank(password) || users.containsKey(id)) {
            return false;
        }
        users.put(id, new User(password, isStudent));
        return true;
    }

    boolean login(String id, String password) {
        User user = users.get(id);
        if (user == null || !user.password().equals(password)) {
            return false;
        }
        loggedIn.add(id);
        return true;
    }

    void logout(String id) {
        loggedIn.remove(id);
    }

    boolean isLoggedIn(String id) {
        return loggedIn.contains(id);
    }

    boolean isStudent(String id) {
        User user = users.get(id);
        return user != null && user.isStudent();
    }
}
