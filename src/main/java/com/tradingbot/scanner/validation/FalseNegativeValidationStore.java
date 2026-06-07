package com.tradingbot.scanner.validation;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class FalseNegativeValidationStore {

    private static final int MAX_CAPTURES = 5_000;

    private final CopyOnWriteArrayList<FalseNegativeCapture> captures = new CopyOnWriteArrayList<>();

    public void append(FalseNegativeCapture row) {
        if (row == null) {
            return;
        }
        captures.add(row);
        while (captures.size() > MAX_CAPTURES) {
            captures.remove(0);
        }
    }

    public List<FalseNegativeCapture> all() {
        return List.copyOf(captures);
    }

    public FalseNegativeCapture findById(String id) {
        if (id == null) {
            return null;
        }
        return captures.stream().filter(c -> id.equals(c.getId())).findFirst().orElse(null);
    }
}
