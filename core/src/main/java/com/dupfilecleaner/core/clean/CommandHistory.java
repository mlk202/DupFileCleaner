package com.dupfilecleaner.core.clean;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Çalıştırılan komutları yığında (stack) tutar; en son yapılan ilk geri alınır.
 * Sadece geri alınabilir komutlar yığına eklenir.
 */
public class CommandHistory {

    private final Deque<Command> stack = new ArrayDeque<Command>();

    public void run(Command command) {
        command.execute();
        if (command.canUndo()) stack.push(command);
    }

    public boolean canUndo() {
        return !stack.isEmpty();
    }

    public Command undoLast() {
        if (stack.isEmpty()) return null;
        Command c = stack.pop();
        c.undo();
        return c;
    }

    public void clear() {
        stack.clear();
    }
}
