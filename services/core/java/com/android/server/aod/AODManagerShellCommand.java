/*
 * Copyright (C) 2024 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.server.aod;

import android.content.Context;
import android.content.Intent;
import android.os.ShellCommand;
import android.os.UserHandle;

import java.io.PrintWriter;

/**
 * Shell command handler for {@code cmd AODManagerService}.
 *
 * <p>Supported commands:
 * <ul>
 *   <li>{@code help} – prints usage text</li>
 *   <li>{@code tsp [ACTION_INFO] [-x X] [-y Y] [-user USER_ID]} – sends a synthetic TSP event
 *       to the AOD service via a broadcast</li>
 * </ul>
 *
 * <p>Access is restricted to shell/root UID by {@link AODManagerService}.
 */
public final class AODManagerShellCommand extends ShellCommand {

    /** Intent action used to deliver synthetic touch events to the AOD service app. */
    private static final String ACTION_CHANGE_AOD_MODE =
            "com.samsung.android.app.aodservice.intent.action.CHANGE_AOD_MODE";

    /** Permission required to receive the AOD broadcast. */
    private static final String BROADCAST_PERMISSION =
            "com.samsung.android.app.aodservice.permission.BROADCAST_RECEIVER";

    /** TSP action: tap-to-show gesture. */
    private static final int ACTION_TAP_TO_SHOW = 8;
    /** TSP action: press gesture. */
    private static final int ACTION_PRESS       = 9;
    /** TSP action: long-press gesture. */
    private static final int ACTION_LONG_PRESS  = 10;
    /** TSP action: double-tap gesture. */
    private static final int ACTION_DOUBLE_TAP  = 11;

    /** Context used to send broadcasts. Injected by {@link AODManagerService.BinderService}. */
    Context mContext;

    // -------------------------------------------------------------------------
    // ShellCommand overrides
    // -------------------------------------------------------------------------

    @Override
    public int onCommand(String cmd) {
        if (cmd == null) {
            return handleDefaultCommands(cmd);
        }
        try {
            switch (cmd) {
                case "tsp":
                    runTspEvent();
                    return 0;
                case "help":
                    onHelp();
                    return 0;
                default:
                    getErrPrintWriter().println("Unknown command: " + cmd);
                    return 0;
            }
        } catch (Exception e) {
            getErrPrintWriter().println("Error while executing command: " + cmd);
            e.printStackTrace(getErrPrintWriter());
            return -1;
        }
    }

    @Override
    public void onHelp() {
        PrintWriter pw = getOutPrintWriter();
        pw.println("aod service commands:");
        pw.println("");
        pw.println("NOTE: when aod is shown, the command should be executed,"
                + " and -user USER_ID is optional argument.");
        pw.println("  help");
        pw.println("    Prints this help text.");
        pw.println("");
        pw.println("  tsp [ACTION_INFO] [-x X_POSITION] [-y Y_POSITION] [-user USER_ID]");
        pw.println("    Send tsp event with the below arguments.");
        pw.println("      ACTION_INFO");
        pw.println("          8  : tap to show");
        pw.println("          9  : press");
        pw.println("          10 : long press");
        pw.println("          11 : double tap");
        pw.println("      X_POSITION : x position with integer value");
        pw.println("      Y_POSITION : y position with integer value");
        pw.println("      USER_ID : user id (optional argument)");
        pw.println("");
    }

    // -------------------------------------------------------------------------
    // Command implementations
    // -------------------------------------------------------------------------

    /**
     * Handles the {@code tsp} command. Parses the action code and optional {@code -x},
     * {@code -y}, and {@code -user} arguments, then broadcasts an
     * {@link #ACTION_CHANGE_AOD_MODE} intent to the AOD service app.
     *
     * @throws IllegalArgumentException if an unknown action code or option is encountered
     */
    private void runTspEvent() {
        int action = Integer.parseInt(getNextArgRequired());

        switch (action) {
            case ACTION_TAP_TO_SHOW:
            case ACTION_PRESS:
            case ACTION_LONG_PRESS:
            case ACTION_DOUBLE_TAP:
                break;
            default:
                getErrPrintWriter().println("Unknown ACTION_INFO: " + action);
                throw new IllegalArgumentException();
        }

        int x = 0;
        int y = 0;
        UserHandle userHandle = UserHandle.CURRENT;

        String option;
        while ((option = getNextOption()) != null) {
            switch (option) {
                case "-x":
                    x = Integer.parseInt(getNextArgRequired());
                    break;
                case "-y":
                    y = Integer.parseInt(getNextArgRequired());
                    break;
                case "-user":
                    userHandle = new UserHandle(Integer.parseInt(getNextArgRequired()));
                    break;
                default:
                    getErrPrintWriter().println("Unknown option: " + option);
                    throw new IllegalArgumentException();
            }
        }

        getOutPrintWriter().println("aod service commands: runTspEvent : info: "
                + actionToString(action) + " , x: " + x + " , y: " + y
                + " , userId: " + userHandle);

        Intent intent = new Intent(ACTION_CHANGE_AOD_MODE);
        intent.putExtra("info", action);
        intent.putExtra("location", new float[]{x, y});
        intent.addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY);
        mContext.sendBroadcastAsUser(intent, userHandle, BROADCAST_PERMISSION);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Returns a human-readable label for a TSP action code.
     *
     * @param action one of the {@code ACTION_*} constants
     * @return display name for the action, or an empty string if unknown
     */
    private static String actionToString(int action) {
        switch (action) {
            case ACTION_TAP_TO_SHOW: return "tap to show(8)";
            case ACTION_PRESS:       return "press(9)";
            case ACTION_LONG_PRESS:  return "long press(10)";
            case ACTION_DOUBLE_TAP:  return "double tap(11)";
            default:                 return "";
        }
    }
}
