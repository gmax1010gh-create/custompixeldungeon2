/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import org.luaj.vm2.*;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.*;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/**
 * Secure, sandboxed Lua execution environment for mod scripts powered by LuaJ.
 *
 * Security & Reliability Features:
 * - Installs LuaC compiler & LoadState so Lua source compiles and executes properly
 * - Allows safe libraries (base, bit32, string, table, math) including pairs/next/ipairs
 * - Blocks dangerous globals (os, io, debug, require, load, loadstring, dofile, loadfile, module, package, setfenv, getfenv)
 * - Enforces execution timeouts via both Future.get() cancellation AND an internal instruction-count hook
 * - Provides static syntax validation for WndCodeEditor
 */
public class LuaSandbox {

    private static final long DEFAULT_MEMORY_LIMIT_BYTES = 50L * 1024 * 1024;
    private static final long DEFAULT_TIMEOUT_MILLIS = 250;
    private static final int MAX_ERROR_COUNT = 10;

    private static final Set<String> BLOCKED_FUNCTIONS = new HashSet<>(Arrays.asList(
            "os", "io", "debug", "require", "load", "loadstring", "dofile",
            "loadfile", "module", "package", "setfenv", "getfenv"
    ));

    private final String modId;
    private long memoryLimit;
    private long timeout;
    private boolean initialized;
    private boolean luaAvailable;
    private final Map<String, Object> globals;
    private long lastExecutionTime;
    private Globals luaGlobals;
    private volatile long activeDeadlineMs = 0L;
    private int instructionCounter = 0;

    private int executionCount;
    private int errorCount;

    private static final ExecutorService executor = Executors.newCachedThreadPool(new ThreadFactory() {
        private int threadNumber = 0;

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "LuaSandbox-" + (threadNumber++));
            thread.setDaemon(true);
            return thread;
        }
    });

    /**
     * Internal debug library used purely to abort infinite loops when execution exceeds timeout.
     * The 'debug' global itself is removed right after installation so scripts cannot access it.
     */
    private class TimeoutDebugLib extends DebugLib {
        @Override
        public void onInstruction(int pc, Varargs v, int top) {
            if ((++instructionCounter & 255) == 0) {
                long deadline = activeDeadlineMs;
                if (deadline > 0L && System.currentTimeMillis() > deadline) {
                    throw new LuaError("Lua execution timeout exceeded (" + timeout + "ms)");
                }
            }
            super.onInstruction(pc, v, top);
        }
    }

    public LuaSandbox(String modId) {
        if (modId == null || modId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mod ID cannot be null or empty");
        }
        this.modId = modId;
        this.memoryLimit = DEFAULT_MEMORY_LIMIT_BYTES;
        this.timeout = DEFAULT_TIMEOUT_MILLIS;
        this.initialized = false;
        this.luaAvailable = false;
        this.globals = new ConcurrentHashMap<>();
        this.executionCount = 0;
        this.errorCount = 0;

        initialize();
    }

    private void initialize() {
        try {
            Class.forName("org.luaj.vm2.LuaValue");
            initializeLuaEnvironment();
            luaAvailable = true;
            initialized = true;
            safeLog("LuaSandbox initialized for mod: " + modId);
        } catch (ClassNotFoundException e) {
            luaAvailable = false;
            initialized = true;
            safeWarn("LuaJ library not found - Lua scripting disabled for mod: " + modId);
        } catch (Exception e) {
            luaAvailable = false;
            initialized = false;
            safeWarn("Failed to initialize Lua sandbox for mod " + modId + ": " + e.getMessage());
        }
    }

    private void initializeLuaEnvironment() {
        luaGlobals = new Globals();

        // BaseLib + PackageLib MUST load first so package.loaded exists for subsequent libs
        luaGlobals.load(new BaseLib());
        luaGlobals.load(new PackageLib());
        luaGlobals.load(new Bit32Lib());
        luaGlobals.load(new StringLib());
        luaGlobals.load(new TableLib());
        luaGlobals.load(new MathLib());

        // Install internal instruction-count timeout hook, then remove debug global from scripts
        luaGlobals.load(new TimeoutDebugLib());

        // Install Lua bytecode loader and source compiler so load(String) actually works!
        LoadState.install(luaGlobals);
        LuaC.install(luaGlobals);

        // Strip dangerous globals (including package, require, os, io, debug, load, dofile)
        for (String blocked : BLOCKED_FUNCTIONS) {
            luaGlobals.set(blocked, LuaValue.NIL);
        }

        // Route print() cleanly to game log / stdout without crashing headless tests
        final String id = this.modId;
        luaGlobals.set("print", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i <= args.narg(); i++) {
                    if (i > 1) sb.append('\t');
                    sb.append(args.arg(i).tojstring());
                }
                safeLog("[" + id + "] " + sb);
                return LuaValue.NONE;
            }
        });
    }

    /**
     * Validate Lua syntax without executing the code.
     *
     * @return {@code null} if syntax is valid, otherwise a human-readable error message.
     */
    public static String validateSyntax(String luaCode) {
        if (luaCode == null || luaCode.trim().isEmpty()) {
            return null;
        }
        try {
            byte[] bytes = luaCode.getBytes(StandardCharsets.UTF_8);
            LuaC.instance.compile(new ByteArrayInputStream(bytes), "code.lua");
            return null;
        } catch (LuaError e) {
            return e.getMessage();
        } catch (Exception e) {
            return e.getMessage() != null ? e.getMessage() : "Invalid Lua syntax";
        }
    }

    public void addGlobal(String name, Object value) {
        if (name == null || name.trim().isEmpty()) {
            safeWarn("Cannot add global with null or empty name");
            return;
        }
        if (BLOCKED_FUNCTIONS.contains(name)) {
            safeWarn("Cannot add global '" + name + "' - name is blocked for security");
            return;
        }
        globals.put(name, value);
        if (luaAvailable && luaGlobals != null) {
            if (value instanceof LuaValue) {
                luaGlobals.set(name, (LuaValue) value);
            } else if (value instanceof LuaGameAPI) {
                luaGlobals.set(name, ((LuaGameAPI) value).toLuaTable());
            } else {
                luaGlobals.set(name, CoerceJavaToLua.coerce(value));
            }
        }
    }

    public Object getGlobal(String name) {
        if (!luaAvailable || luaGlobals == null || name == null) return null;
        LuaValue val = luaGlobals.get(name);
        return convertLuaToJava(val);
    }

    public boolean hasFunction(String functionName) {
        if (!luaAvailable || luaGlobals == null || functionName == null || functionName.trim().isEmpty()) {
            return false;
        }
        LuaValue val = luaGlobals.get(functionName);
        return val != null && val.isfunction();
    }

    public Object execute(String luaCode) {
        if (!initialized || !luaAvailable) {
            return null;
        }
        if (luaCode == null || luaCode.trim().isEmpty()) {
            return null;
        }
        if (errorCount >= MAX_ERROR_COUNT) {
            safeWarn("Mod " + modId + " has exceeded error limit, execution disabled");
            return null;
        }

        executionCount++;
        return runWithTimeout(() -> {
            LuaValue chunk = luaGlobals.load(luaCode, modId + ".lua");
            LuaValue result = chunk.call();
            return convertLuaToJava(result);
        }, "executing Lua");
    }

    /**
     * Call a global Lua function directly with native {@link LuaValue} arguments (no eval string building).
     */
    public LuaValue callFunctionRaw(String functionName, LuaValue... args) {
        if (!initialized || !luaAvailable || functionName == null || functionName.trim().isEmpty()) {
            return LuaValue.NIL;
        }
        if (errorCount >= MAX_ERROR_COUNT) {
            return LuaValue.NIL;
        }

        LuaValue fn = luaGlobals.get(functionName);
        if (fn == null || !fn.isfunction()) {
            return LuaValue.NIL;
        }

        executionCount++;
        Object result = runWithTimeout(() -> {
            Varargs res = (args == null || args.length == 0)
                    ? fn.invoke(LuaValue.NONE)
                    : fn.invoke(LuaValue.varargsOf(args));
            return res.arg1();
        }, "calling Lua function " + functionName);

        return result instanceof LuaValue ? (LuaValue) result : LuaValue.NIL;
    }

    /**
     * Call a global Lua function with Java arguments coerced safely to Lua values.
     */
    public Object callFunction(String functionName, Object... args) {
        if (!initialized || !luaAvailable || functionName == null || functionName.trim().isEmpty()) {
            return null;
        }
        if (errorCount >= MAX_ERROR_COUNT) {
            return null;
        }

        LuaValue[] luaArgs = new LuaValue[args == null ? 0 : args.length];
        for (int i = 0; i < luaArgs.length; i++) {
            luaArgs[i] = toLuaValue(args[i]);
        }

        LuaValue raw = callFunctionRaw(functionName, luaArgs);
        return convertLuaToJava(raw);
    }

    public static LuaValue toLuaValue(Object obj) {
        if (obj == null) return LuaValue.NIL;
        if (obj instanceof LuaValue) return (LuaValue) obj;
        if (obj instanceof Boolean) return LuaValue.valueOf((Boolean) obj);
        if (obj instanceof Integer) return LuaValue.valueOf((Integer) obj);
        if (obj instanceof Long) return LuaValue.valueOf((Long) obj);
        if (obj instanceof Double) return LuaValue.valueOf((Double) obj);
        if (obj instanceof Float) return LuaValue.valueOf(((Float) obj).doubleValue());
        if (obj instanceof String) return LuaValue.valueOf((String) obj);
        if (obj instanceof Map) {
            LuaTable table = new LuaTable();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) obj).entrySet()) {
                if (entry.getKey() != null) {
                    table.set(toLuaValue(entry.getKey()), toLuaValue(entry.getValue()));
                }
            }
            return table;
        }
        if (obj instanceof Collection) {
            LuaTable table = new LuaTable();
            int idx = 1;
            for (Object item : (Collection<?>) obj) {
                table.set(idx++, toLuaValue(item));
            }
            return table;
        }
        return CoerceJavaToLua.coerce(obj);
    }

    private Object runWithTimeout(Callable<Object> task, String actionLabel) {
        long startTime = System.currentTimeMillis();
        instructionCounter = 0;
        activeDeadlineMs = startTime + timeout;
        Future<Object> future = executor.submit(() -> {
            try {
                return task.call();
            } catch (LuaError e) {
                throw new RuntimeException("Lua error: " + e.getMessage(), e);
            }
        });

        try {
            Object result = future.get(timeout, TimeUnit.MILLISECONDS);
            lastExecutionTime = System.currentTimeMillis() - startTime;
            return result;
        } catch (TimeoutException e) {
            future.cancel(true);
            errorCount++;
            safeWarn("Lua execution timeout in mod " + modId + " (exceeded " + timeout + "ms)");
            return null;
        } catch (InterruptedException e) {
            future.cancel(true);
            errorCount++;
            Thread.currentThread().interrupt();
            safeWarn("Lua execution interrupted in mod " + modId);
            return null;
        } catch (ExecutionException e) {
            errorCount++;
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            safeWarn("Error " + actionLabel + " in mod " + modId + ": " + cause.getMessage());
            return null;
        } catch (Exception e) {
            errorCount++;
            safeWarn("Unexpected error " + actionLabel + " in mod " + modId + ": " + e.getMessage());
            return null;
        } finally {
            activeDeadlineMs = 0L;
        }
    }

    private Object convertLuaToJava(LuaValue value) {
        if (value == null || value.isnil()) {
            return null;
        } else if (value.isboolean()) {
            return value.toboolean();
        } else if (value.isint()) {
            return value.toint();
        } else if (value.isnumber()) {
            return value.todouble();
        } else if (value.isstring()) {
            return value.tojstring();
        } else if (value.istable()) {
            return value;
        } else if (value.isuserdata()) {
            return value.touserdata();
        } else {
            return value.tojstring();
        }
    }

    public void setMemoryLimit(long bytes) {
        if (bytes <= 0) {
            safeWarn("Invalid memory limit: " + bytes + " (must be positive)");
            return;
        }
        this.memoryLimit = bytes;
    }

    public void setTimeout(long millis) {
        if (millis <= 0) {
            safeWarn("Invalid timeout: " + millis + " (must be positive)");
            return;
        }
        this.timeout = millis;
    }

    public void cleanup() {
        activeDeadlineMs = 0L;
        globals.clear();
        luaGlobals = null;
        initialized = false;
        safeLog("LuaSandbox cleaned up for mod: " + modId);
    }

    public boolean isLuaAvailable() {
        return luaAvailable && initialized;
    }

    public String getModId() {
        return modId;
    }

    public SandboxStats getStats() {
        return new SandboxStats(executionCount, errorCount, lastExecutionTime, memoryLimit, timeout, luaAvailable);
    }

    public void resetErrorCount() {
        errorCount = 0;
    }

    private void safeLog(String msg) {
        try {
            if (Gdx.app != null) {
                GLog.i(msg);
            } else {
                System.out.println(msg);
            }
        } catch (Throwable ignored) {}
    }

    private void safeWarn(String msg) {
        try {
            if (Gdx.app != null) {
                GLog.w(msg);
            } else {
                System.err.println(msg);
            }
        } catch (Throwable ignored) {}
    }

    public static class SandboxStats {
        public final int executionCount;
        public final int errorCount;
        public final long lastExecutionTime;
        public final long memoryLimit;
        public final long timeout;
        public final boolean luaAvailable;

        SandboxStats(int executionCount, int errorCount, long lastExecutionTime,
                     long memoryLimit, long timeout, boolean luaAvailable) {
            this.executionCount = executionCount;
            this.errorCount = errorCount;
            this.lastExecutionTime = lastExecutionTime;
            this.memoryLimit = memoryLimit;
            this.timeout = timeout;
            this.luaAvailable = luaAvailable;
        }

        @Override
        public String toString() {
            return String.format("SandboxStats{executions=%d, errors=%d, lastTime=%dms, limit=%dMB, timeout=%dms, available=%b}",
                    executionCount, errorCount, lastExecutionTime, memoryLimit / (1024 * 1024), timeout, luaAvailable);
        }
    }

    public static void shutdownExecutor() {
        if (!executor.isShutdown()) {
            executor.shutdownNow();
        }
    }
}
