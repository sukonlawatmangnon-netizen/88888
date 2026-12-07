package com.greatone.forgotten;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** ตัวหน่วงเวลาแบบง่ายๆ (นับเป็น tick ฝั่งเซิร์ฟเวอร์) */
public class Scheduler {
    private static final List<Task> TASKS = new ArrayList<>();

    private static class Task {
        int left;
        final Runnable run;
        Task(int left, Runnable run) { this.left = left; this.run = run; }
    }

    public static void later(int ticks, Runnable r) {
        synchronized (TASKS) { TASKS.add(new Task(ticks, r)); }
    }

    public static void tick() {
        List<Runnable> due = new ArrayList<>();
        synchronized (TASKS) {
            Iterator<Task> it = TASKS.iterator();
            while (it.hasNext()) {
                Task t = it.next();
                if (--t.left <= 0) { due.add(t.run); it.remove(); }
            }
        }
        for (Runnable r : due) {
            try { r.run(); } catch (Exception ex) { ex.printStackTrace(); }
        }
    }
}
