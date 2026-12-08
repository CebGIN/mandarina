package mandarina.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class Recorder {

    static final List<String> EVENTS = Collections.synchronizedList(new ArrayList<>());

    private Recorder() {
    }

    static void clear() {
        EVENTS.clear();
    }

    static void add(String event) {
        EVENTS.add(event);
    }

    static List<String> events() {
        synchronized (EVENTS) {
            return List.copyOf(EVENTS);
        }
    }
}
