// src/main/java/dev/nightlib/bind/NightInputBind.java
package dev.nightlib.bind;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.Locale;

public record NightInputBind(boolean isMouse, int code, int modifiers) {
    public static final int MOD_SHIFT = InputConstants.MOD_SHIFT;
    public static final int MOD_CONTROL = InputConstants.MOD_CONTROL;
    public static final int MOD_ALT = InputConstants.MOD_ALT;

    public static final NightInputBind NONE = new NightInputBind(false, -1, 0);

    public NightInputBind(boolean isMouse, int code) {
        this(isMouse, code, 0);
    }

    public static NightInputBind key(int keyCode) {
        return new NightInputBind(false, keyCode, 0);
    }

    public static NightInputBind key(int keyCode, int modifiers) {
        return new NightInputBind(false, keyCode, modifiers & (MOD_SHIFT | MOD_CONTROL | MOD_ALT));
    }

    public static NightInputBind mouse(int button) {
        return new NightInputBind(true, button, 0);
    }

    public boolean isBound() {
        return code >= 0;
    }

    public boolean matches(boolean mouseEvent, int eventCode, int activeModifiers) {
        if (!isBound() || this.isMouse != mouseEvent || this.code != eventCode) {
            return false;
        }
        if (this.modifiers == 0) {
            return true;
        }
        int relevant = activeModifiers & (MOD_SHIFT | MOD_CONTROL | MOD_ALT);
        return (relevant & this.modifiers) == this.modifiers;
    }

    public String formatLabel() {
        if (!isBound()) {
            return "Bind";
        }
        String prefix = formatModifierPrefix();
        if (isMouse) {
            String mb = switch (code) {
                case InputConstants.MOUSE_BUTTON_LEFT -> "MB1";
                case InputConstants.MOUSE_BUTTON_RIGHT -> "MB2";
                case InputConstants.MOUSE_BUTTON_MIDDLE -> "MB3";
                case InputConstants.MOUSE_BUTTON_4 -> "MB4";
                case InputConstants.MOUSE_BUTTON_5 -> "MB5";
                case InputConstants.MOUSE_BUTTON_6 -> "MB6";
                case InputConstants.MOUSE_BUTTON_7 -> "MB7";
                case InputConstants.MOUSE_BUTTON_8 -> "MB8";
                default -> "M" + code;
            };
            return prefix + mb;
        }
        String keyStr = switch (code) {
            case InputConstants.KEY_LSHIFT -> "LSHF";
            case InputConstants.KEY_RSHIFT -> "RSHF";
            case InputConstants.KEY_LCONTROL -> "LCTL";
            case InputConstants.KEY_RCONTROL -> "RCTL";
            case InputConstants.KEY_LALT -> "LALT";
            case InputConstants.KEY_RALT -> "RALT";
            case InputConstants.KEY_CAPSLOCK -> "CAPS";
            case InputConstants.KEY_TAB -> "TAB";
            case InputConstants.KEY_SPACE -> "SPC";
            case InputConstants.KEY_RETURN -> "ENT";
            case InputConstants.KEY_INSERT -> "INS";
            case InputConstants.KEY_HOME -> "HOME";
            case InputConstants.KEY_END -> "END";
            case InputConstants.KEY_PAGEUP -> "PGUP";
            case InputConstants.KEY_PAGEDOWN -> "PGDN";
            case InputConstants.KEY_UP -> "UP";
            case InputConstants.KEY_DOWN -> "DOWN";
            case InputConstants.KEY_LEFT -> "LEFT";
            case InputConstants.KEY_RIGHT -> "RGHT";
            default -> {
                String raw = InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName().getString().trim();
                if (raw.isEmpty()) {
                    yield "K" + code;
                }
                String upper = raw.toUpperCase(Locale.ROOT);
                yield upper.length() > 5 ? upper.substring(0, 5) : upper;
            }
        };
        return prefix + keyStr;
    }

    private String formatModifierPrefix() {
        if (modifiers == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(6);
        if ((modifiers & MOD_CONTROL) != 0) sb.append("C+");
        if ((modifiers & MOD_ALT) != 0) sb.append("A+");
        if ((modifiers & MOD_SHIFT) != 0) sb.append("S+");
        return sb.toString();
    }
}
