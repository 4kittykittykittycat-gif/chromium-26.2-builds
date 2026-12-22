package eagler.oneclient.mods;

import eagler.oneclient.Module;

/** ConfirmResetKeys: asks before resetting every key bind. */
public final class ConfirmResetKeys extends Module {
   public ConfirmResetKeys() {
      super("confirmresetkeys", "Confirm Reset Keys", "Ask before resetting all key binds.", Category.QOL, "ConfirmResetKeys", true);
   }
}
